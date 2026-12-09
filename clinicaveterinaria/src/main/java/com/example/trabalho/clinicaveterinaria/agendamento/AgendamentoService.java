package com.example.trabalho.clinicaveterinaria.agendamento;
 
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
 
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
 
import com.example.trabalho.clinicaveterinaria.agendamento.dto.AgendamentoCreateRequest;
import com.example.trabalho.clinicaveterinaria.agendamento.dto.AgendamentoRemarcarRequest;
import com.example.trabalho.clinicaveterinaria.agendamento.dto.AgendamentoResponse;
import com.example.trabalho.clinicaveterinaria.agendamento.dto.AgendamentoSearchRequest;
import com.example.trabalho.clinicaveterinaria.animal.Animal;
import com.example.trabalho.clinicaveterinaria.animal.AnimalService;
import com.example.trabalho.clinicaveterinaria.common.enums.Permissao;
import com.example.trabalho.clinicaveterinaria.common.enums.Status;
import com.example.trabalho.clinicaveterinaria.common.enums.StatusAgendamento;
import com.example.trabalho.clinicaveterinaria.common.exception.RegraDeNegocioException;
import com.example.trabalho.clinicaveterinaria.core.security.UsuarioAutenticado;
import com.example.trabalho.clinicaveterinaria.usuario.Usuario;
import com.example.trabalho.clinicaveterinaria.usuario.UsuarioService;
 
import jakarta.persistence.criteria.Predicate;
import lombok.AllArgsConstructor;
 
@Service
@AllArgsConstructor
public class AgendamentoService {
 
    private static final LocalTime ABERTURA = LocalTime.of(8, 0);
    private static final LocalTime ULTIMO_INICIO = LocalTime.of(18, 0);
    private static final long DURACAO_MINUTOS = 30;
 
    private static final String SO_PENDENTE_CANCELAR = "Somente agendamentos pendentes podem ser cancelados";
    private static final String SO_PENDENTE_REMARCAR = "Somente agendamentos pendentes podem ser remarcados";
    private static final String SO_PENDENTE_ATENDER = "Somente agendamentos pendentes podem ser atendidos";
 
    private final AgendamentoRepository agendamentoRepository;
    private final AnimalService animalService;
    private final UsuarioService usuarioService;
 
    private AgendamentoResponse toResponse(Agendamento agendamento) {
        return new AgendamentoResponse(
            agendamento.getId(),
            agendamento.getDataHora(),
            agendamento.getMotivo(),
            agendamento.getStatusAgendamento(),
            agendamento.getAnimal().getId(),
            agendamento.getAnimal().getNome(),
            agendamento.getVeterinario().getId(),
            agendamento.getVeterinario().getNome()
        );
    }
 
    private ResponseStatusException naoEncontrado() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Agendamento não encontrado");
    }
 
    private Agendamento buscarAtivo(Long id) {
        return agendamentoRepository.findByIdAndStatus(id, Status.ATIVO)
            .orElseThrow(this::naoEncontrado);
    }
 
    private boolean ehDono(Agendamento agendamento, UsuarioAutenticado ator) {
        return agendamento.getAnimal().getDono().getId().equals(ator.getId());
    }
 
    private boolean ehResponsavel(Agendamento agendamento, UsuarioAutenticado ator) {
        return agendamento.getVeterinario().getId().equals(ator.getId());
    }
 
    // Agendamento do cliente (dono do animal). Para os demais ele "não existe" (404)
    private Agendamento buscarDoDono(Long id, UsuarioAutenticado ator) {
        Agendamento agendamento = buscarAtivo(id);
 
        if (!ehDono(agendamento, ator)) {
            throw naoEncontrado();
        }
        return agendamento;
    }
 
    // Agendamento da agenda do veterinário responsável. Para os demais ele "não existe" (404)
    private Agendamento buscarDoResponsavel(Long id, UsuarioAutenticado ator) {
        Agendamento agendamento = buscarAtivo(id);
 
        if (!ehResponsavel(agendamento, ator)) {
            throw naoEncontrado();
        }
        return agendamento;
    }
 
    private void exigirPendente(Agendamento agendamento, String mensagem) {
        if (agendamento.getStatusAgendamento() != StatusAgendamento.PENDENTE) {
            throw new RegraDeNegocioException(mensagem);
        }
    }
 
    // Valida data e hora e devolve o LocalDateTime (com minutos, sem segundos)
    private LocalDateTime validarHorario(LocalDate data, LocalTime hora) {
        LocalTime inicio = hora.truncatedTo(ChronoUnit.MINUTES);
        LocalDateTime dataHora = LocalDateTime.of(data, inicio);
        LocalDateTime agora = LocalDateTime.now();
 
        if (!dataHora.isAfter(agora)) {
            if (data.isBefore(agora.toLocalDate())) {
                throw new RegraDeNegocioException("data", "A data não pode estar no passado");
            }
            throw new RegraDeNegocioException("hora", "O horário informado já passou");
        }
 
        DayOfWeek dia = data.getDayOfWeek();
        if (dia == DayOfWeek.SATURDAY || dia == DayOfWeek.SUNDAY) {
            throw new RegraDeNegocioException("data", "A clínica atende apenas de segunda a sexta-feira");
        }
 
        if (inicio.isBefore(ABERTURA) || inicio.isAfter(ULTIMO_INICIO)) {
            throw new RegraDeNegocioException("hora", "O horário de início deve ser entre 08:00 e 18:00");
        }
 
        return dataHora;
    }
 
    // idIgnorado: usado na remarcação, para o agendamento não conflitar consigo mesmo
    private void validarDisponibilidade(
            Long idAnimal,
            Long idVeterinario,
            LocalDateTime dataHora,
            Long idIgnorado) {
 
        LocalDateTime inicio = dataHora.minusMinutes(DURACAO_MINUTOS);
        LocalDateTime fim = dataHora.plusMinutes(DURACAO_MINUTOS);
 
        if (existeOutro(agendamentoRepository.buscarIdsPendentesDoAnimal(idAnimal, inicio, fim), idIgnorado)) {
            throw new RegraDeNegocioException("hora", "O animal já possui um agendamento pendente nesse horário");
        }
 
        if (existeOutro(agendamentoRepository.buscarIdsPendentesDoVeterinario(idVeterinario, inicio, fim), idIgnorado)) {
            throw new RegraDeNegocioException("hora", "O veterinário já possui um agendamento pendente nesse horário");
        }
    }
 
    private boolean existeOutro(List<Long> ids, Long idIgnorado) {
        return ids.stream().anyMatch(id -> !id.equals(idIgnorado));
    }
 
    // O animal precisa ser do cliente autenticado (404 se for de outro cliente)
    @Transactional
    public AgendamentoResponse criar(AgendamentoCreateRequest request, UsuarioAutenticado ator) {
        LocalDateTime dataHora = validarHorario(request.data(), request.hora());
 
        Animal animal = animalService.buscarAtivoDoDono(request.idAnimal(), ator);
        Usuario veterinario = usuarioService.buscarAtivoComPermissao(
            request.idVeterinario(), Permissao.VETERINARIO);
 
        validarDisponibilidade(animal.getId(), veterinario.getId(), dataHora, null);
 
        Agendamento agendamento = new Agendamento();
        agendamento.setDataHora(dataHora);
        agendamento.setMotivo(request.motivo().trim());
        agendamento.setAnimal(animal);
        agendamento.setVeterinario(veterinario);
        // statusAgendamento nasce PENDENTE e status nasce ATIVO (padrões da entidade)
 
        return toResponse(agendamentoRepository.save(agendamento));
    }
 
    @Transactional(readOnly = true)
    public Page<AgendamentoResponse> pesquisar(
            AgendamentoSearchRequest request,
            UsuarioAutenticado ator,
            Pageable pageable) {
 
        Specification<Agendamento> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
 
            // Somente agendamentos ativos (os inativados em cascata ficam ocultos)
            predicates.add(cb.equal(root.get("status"), Status.ATIVO));
 
            // Escopo do ator: o filtro enviado pelo navegador nunca amplia o que ele enxerga
            switch (ator.getPermissao()) {
                case CLIENTE -> predicates.add(
                    cb.equal(root.get("animal").get("dono").get("id"), ator.getId()));
                case VETERINARIO -> predicates.add(
                    cb.equal(root.get("veterinario").get("id"), ator.getId()));
                case ADM -> { }
            }
 
            if (request.idAnimal() != null) {
                predicates.add(cb.equal(root.get("animal").get("id"), request.idAnimal()));
            }
 
            if (request.idVeterinario() != null) {
                predicates.add(cb.equal(root.get("veterinario").get("id"), request.idVeterinario()));
            }
 
            if (request.statusAgendamento() != null) {
                predicates.add(cb.equal(root.get("statusAgendamento"), request.statusAgendamento()));
            }
 
            if (request.dataInicio() != null) {
                predicates.add(
                    cb.greaterThanOrEqualTo(
                        root.get("dataHora"),
                        request.dataInicio().atStartOfDay()
                    )
                );
            }
 
            if (request.dataFim() != null) {
                predicates.add(
                    cb.lessThan(
                        root.get("dataHora"),
                        request.dataFim().plusDays(1).atStartOfDay()
                    )
                );
            }
 
            return cb.and(predicates.toArray(new Predicate[0]));
        };
 
        return agendamentoRepository.findAll(specification, pageable)
            .map(this::toResponse);
    }
 
    // Usado pela tela de remarcação (só o cliente dono remarca)
    @Transactional(readOnly = true)
    public AgendamentoResponse buscarPorId(Long id, UsuarioAutenticado ator) {
        return toResponse(buscarDoDono(id, ator));
    }
 
    // Abre a tela de remarcação: só o cliente dono, e só PENDENTE
    @Transactional(readOnly = true)
    public AgendamentoResponse buscarParaRemarcacao(Long id, UsuarioAutenticado ator) {
        Agendamento agendamento = buscarDoDono(id, ator);
        exigirPendente(agendamento, SO_PENDENTE_REMARCAR);
        return toResponse(agendamento);
    }
 
    // Abre a tela de atendimento: só o veterinário responsável, e só PENDENTE
    @Transactional(readOnly = true)
    public AgendamentoResponse buscarParaAtendimento(Long id, UsuarioAutenticado ator) {
        Agendamento agendamento = buscarDoResponsavel(id, ator);
        exigirPendente(agendamento, SO_PENDENTE_ATENDER);
        return toResponse(agendamento);
    }
 
    // Passa o agendamento para REALIZADO. Chamado pelo ConsultaService dentro da
    // transação do atendimento, se algo falhar depois, o status também é desfeito.
    // Só o veterinário responsável pelo agendamento atende.
    @Transactional
    public Agendamento marcarRealizado(Long id, UsuarioAutenticado ator) {
        Agendamento agendamento = buscarDoResponsavel(id, ator);
        exigirPendente(agendamento, SO_PENDENTE_ATENDER);
 
        agendamento.setStatusAgendamento(StatusAgendamento.REALIZADO);
        return agendamentoRepository.save(agendamento);
    }
 
    // Altera somente data/hora do MESMO registro (o id é preservado). Só o cliente dono.
    @Transactional
    public void remarcar(Long id, AgendamentoRemarcarRequest request, UsuarioAutenticado ator) {
        Agendamento agendamento = buscarDoDono(id, ator);
        exigirPendente(agendamento, SO_PENDENTE_REMARCAR);
 
        LocalDateTime novaDataHora = validarHorario(request.data(), request.hora());
 
        validarDisponibilidade(
            agendamento.getAnimal().getId(),
            agendamento.getVeterinario().getId(),
            novaDataHora,
            agendamento.getId());
 
        agendamento.setDataHora(novaDataHora);
        agendamentoRepository.save(agendamento);
    }
 
    // Cancela quem participa do agendamento: o cliente dono ou o veterinário responsável.
    // Para os demais o agendamento "não existe" (404).
    @Transactional
    public void cancelar(Long id, UsuarioAutenticado ator) {
        Agendamento agendamento = buscarAtivo(id);
 
        if (!ehDono(agendamento, ator) && !ehResponsavel(agendamento, ator)) {
            throw naoEncontrado();
        }
 
        exigirPendente(agendamento, SO_PENDENTE_CANCELAR);
 
        agendamento.setStatusAgendamento(StatusAgendamento.CANCELADO);
        agendamentoRepository.save(agendamento);
    }
}
 