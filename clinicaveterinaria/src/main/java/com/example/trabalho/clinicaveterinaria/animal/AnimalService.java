package com.example.trabalho.clinicaveterinaria.animal;
 
import java.util.ArrayList;
import java.util.List;
 
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
 
import com.example.trabalho.clinicaveterinaria.agendamento.AgendamentoRepository;
import com.example.trabalho.clinicaveterinaria.animal.dto.AnimalCreateRequest;
import com.example.trabalho.clinicaveterinaria.animal.dto.AnimalResponse;
import com.example.trabalho.clinicaveterinaria.animal.dto.AnimalSearchRequest;
import com.example.trabalho.clinicaveterinaria.animal.dto.AnimalUpdateRequest;
import com.example.trabalho.clinicaveterinaria.common.enums.Permissao;
import com.example.trabalho.clinicaveterinaria.common.enums.Status;
import com.example.trabalho.clinicaveterinaria.core.security.UsuarioAutenticado;
import com.example.trabalho.clinicaveterinaria.prontuario.ProntuarioService;
import com.example.trabalho.clinicaveterinaria.usuario.Usuario;
import com.example.trabalho.clinicaveterinaria.usuario.UsuarioService;
 
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import lombok.AllArgsConstructor;
 
@Service
@AllArgsConstructor
public class AnimalService {
 
    private final AnimalRepository animalRepository;
    private final UsuarioService usuarioService;
    private final ProntuarioService prontuarioService;
    private final AgendamentoRepository agendamentoRepository;
 
    private AnimalResponse toResponse(Animal animal) {
        return new AnimalResponse(
            animal.getId(),
            animal.getNome(),
            animal.getEspecie(),
            animal.getDataNascimento(),
            animal.getSexo(),
            animal.getPeso(),
            animal.getDono().getId(),
            animal.getDono().getNome()
        );
    }
 
    private Animal buscarAtivo(Long id) {
        return animalRepository.findByIdAndStatus(id, Status.ATIVO)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Animal não encontrado"
            ));
    }
 
    // Só o dono enxerga e altera o animal: para outro cliente ele "não existe" (404)
    @Transactional(readOnly = true)
    public Animal buscarAtivoDoDono(Long id, UsuarioAutenticado ator) {
        Animal animal = buscarAtivo(id);
 
        if (!animal.getDono().getId().equals(ator.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Animal não encontrado");
        }
        return animal;
    }
 
    // Combobox: cliente só os animais dele; veterinário e ADM, todos
    @Transactional(readOnly = true)
    public List<AnimalResponse> buscarPeloNome(String nome, UsuarioAutenticado ator) {
        List<Animal> animais = ator.getPermissao() == Permissao.CLIENTE
            ? animalRepository.findTop10ByNomeContainingIgnoreCaseAndStatusAndDonoIdOrderByNomeAsc(
                nome.trim(), Status.ATIVO, ator.getId())
            : animalRepository.findTop10ByNomeContainingIgnoreCaseAndStatusOrderByNomeAsc(
                nome.trim(), Status.ATIVO);
 
        return animais.stream()
            .map(this::toResponse)
            .toList();
    }
 
    @Transactional(readOnly = true)
    public Page<AnimalResponse> pesquisar(
            AnimalSearchRequest request,
            UsuarioAutenticado ator,
            Pageable pageable) {
 
        boolean cliente = ator.getPermissao() == Permissao.CLIENTE;
 
        Specification<Animal> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
 
            // Somente animais ativos
            predicates.add(
                cb.equal(root.get("status"), Status.ATIVO)
            );
 
            if (cliente) {
                // O cliente só enxerga os próprios animais, seja qual for o filtro enviado
                predicates.add(
                    cb.equal(root.get("dono").get("id"), ator.getId())
                );
            }
 
            if (request.id() != null) {
                predicates.add(
                    cb.equal(root.get("id"), request.id())
                );
            }
 
            if (request.nome() != null && !request.nome().isBlank()) {
                predicates.add(
                    cb.like(
                        cb.lower(root.get("nome")),
                        "%" + request.nome().trim().toLowerCase() + "%"
                    )
                );
            }
 
            if (request.especie() != null && !request.especie().isBlank()) {
                predicates.add(
                    cb.like(
                        cb.lower(root.get("especie")),
                        "%" + request.especie().trim().toLowerCase() + "%"
                    )
                );
            }
 
            if (request.dataNascimentoInicio() != null) {
                predicates.add(
                    cb.greaterThanOrEqualTo(
                        root.get("dataNascimento"),
                        request.dataNascimentoInicio()
                    )
                );
            }
 
            if (request.dataNascimentoFim() != null) {
                predicates.add(
                    cb.lessThanOrEqualTo(
                        root.get("dataNascimento"),
                        request.dataNascimentoFim()
                    )
                );
            }
 
            if (request.sexo() != null && !request.sexo().isBlank()) {
                predicates.add(
                    cb.equal(
                        cb.lower(root.get("sexo")),
                        request.sexo().trim().toLowerCase()
                    )
                );
            }
 
            if (request.peso() != null) {
                predicates.add(
                    cb.equal(root.get("peso"), request.peso())
                );
            }
 
            // Filtros por dono só fazem sentido para veterinário e ADM
            if (!cliente) {
                if (request.idDono() != null) {
                    predicates.add(
                        cb.equal(
                            root.join("dono", JoinType.INNER).get("id"),
                            request.idDono()
                        )
                    );
                }
 
                if (request.nomeDono() != null && !request.nomeDono().isBlank()) {
                    predicates.add(
                        cb.like(
                            cb.lower(
                                root.join("dono", JoinType.INNER).get("nome")
                            ),
                            "%" + request.nomeDono().trim().toLowerCase() + "%"
                        )
                    );
                }
            }
 
            return cb.and(predicates.toArray(new Predicate[0]));
        };
 
        return animalRepository.findAll(specification, pageable)
            .map(this::toResponse);
    }
 
    // O dono é sempre o cliente autenticado (nunca um id vindo do navegador)
    private Animal toEntity(AnimalCreateRequest request, UsuarioAutenticado ator) {
        Animal animal = new Animal();
 
        animal.setNome(request.nome());
        animal.setEspecie(request.especie());
        animal.setDataNascimento(request.dataNascimento());
        animal.setSexo(request.sexo());
        animal.setPeso(request.peso());
 
        Usuario dono = usuarioService.buscarAtivoComPermissao(ator.getId(), Permissao.CLIENTE);
        animal.setDono(dono);
        animal.setProntuario(prontuarioService.criar(
            request.alergias(),
            request.doencasPreExistentes(),
            request.observacoes()
        ));
 
        return animal;
    }
 
    @Transactional
    public AnimalResponse salvar(AnimalCreateRequest request, UsuarioAutenticado ator) {
        Animal animal = toEntity(request, ator);
        Animal salvo = animalRepository.save(animal);
 
        return toResponse(salvo);
    }
 
    private AnimalUpdateRequest toUpdateRequest(Animal animal) {
        return new AnimalUpdateRequest(
            animal.getNome(),
            animal.getEspecie(),
            animal.getDataNascimento(),
            animal.getSexo(),
            animal.getPeso()
        );
    }
 
    @Transactional(readOnly = true)
    public AnimalUpdateRequest buscarParaEdicao(Long id, UsuarioAutenticado ator) {
        return toUpdateRequest(buscarAtivoDoDono(id, ator));
    }
 
    @Transactional
    public void atualizar(Long id, AnimalUpdateRequest request, UsuarioAutenticado ator) {
        Animal animal = buscarAtivoDoDono(id, ator);
 
        animal.setNome(request.nome());
        animal.setEspecie(request.especie());
        animal.setDataNascimento(request.dataNascimento());
        animal.setSexo(request.sexo());
        animal.setPeso(request.peso());
 
        // O dono e o prontuário existentes são preservados.
        animalRepository.save(animal);
    }
 
    @Transactional
    public void remover(Long id, UsuarioAutenticado ator) {
        Animal animal = buscarAtivoDoDono(id, ator);
 
        animal.setStatus(Status.INATIVO);
        animalRepository.save(animal);
 
        // inativa os agendamentos do animal e as consultas dele
        agendamentoRepository.inativarDoAnimal(id);
    }
}
 