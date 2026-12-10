package com.example.trabalho.clinicaveterinaria.relatorio;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.trabalho.clinicaveterinaria.animal.Animal;
import com.example.trabalho.clinicaveterinaria.animal.AnimalRepository;
import com.example.trabalho.clinicaveterinaria.common.enums.Permissao;
import com.example.trabalho.clinicaveterinaria.common.enums.Status;
import com.example.trabalho.clinicaveterinaria.consulta.Consulta;
import com.example.trabalho.clinicaveterinaria.consulta.ConsultaRepository;
import com.example.trabalho.clinicaveterinaria.core.report.JaspersoftUtil;
import com.example.trabalho.clinicaveterinaria.core.security.UsuarioAutenticado;
import com.example.trabalho.clinicaveterinaria.prontuario.ProntuarioRepository;
import com.example.trabalho.clinicaveterinaria.relatorio.dto.AnimalRelatorioDTO;
import com.example.trabalho.clinicaveterinaria.relatorio.dto.ConsultaRelatorioDTO;
import com.example.trabalho.clinicaveterinaria.relatorio.dto.ProntuarioRelatorioDTO;
import com.example.trabalho.clinicaveterinaria.usuario.Usuario;
import com.example.trabalho.clinicaveterinaria.usuario.UsuarioRepository;

import lombok.RequiredArgsConstructor;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RelatoriosService {

    private final AnimalRepository animalRepository;
    private final ConsultaRepository consultaRepository;
    private final UsuarioRepository usuarioRepository;
    private final ProntuarioRepository prontuarioRepository;

    private static final DateTimeFormatter FORMATO_DATA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final DateTimeFormatter FORMATO_DATA_HORA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

    private static final Locale PT_BR =
            Locale.forLanguageTag("pt-BR");

    public byte[] gerarRelatorioAnimal(
            Long idAnimal, UsuarioAutenticado ator) {

        validarPapel(ator);

        Animal animal = animalRepository
                .findByIdAndStatus(idAnimal, Status.ATIVO)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Animal não encontrado."));

        validarAcesso(animal.getDono().getId(), ator);

        List<ConsultaRelatorioDTO> consultas =
                consultaRepository
                        .findByAgendamentoAnimalIdAndStatusOrderByDataHoraDesc(
                                idAnimal, Status.ATIVO)
                        .stream()
                        .map(this::toConsultaDTO)
                        .toList();

        Map<String, Object> dados =
                toAnimalDTO(animal, consultas).toMap();

        dados.putAll(buscarProntuario(idAnimal).toMap());

        return gerarPdf(
                "animal_individual",
                animal.getDono().getNome(),
                List.of(dados));
    }

    public byte[] gerarRelatorioCliente(
            Long idCliente, UsuarioAutenticado ator) {

        validarPapel(ator);
        validarAcesso(idCliente, ator);

        Usuario cliente = usuarioRepository
                .findByIdAndStatus(idCliente, Status.ATIVO)
                .filter(u -> u.getPermissao() == Permissao.CLIENTE)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Cliente não encontrado."));

        List<Animal> animais = animalRepository
                .findByDonoIdAndStatusOrderByNomeAsc(
                        idCliente, Status.ATIVO);

        List<Long> idsAnimais = animais.stream()
                .map(Animal::getId)
                .toList();

        Map<Long, List<ConsultaRelatorioDTO>> consultasPorAnimal =
                idsAnimais.isEmpty()
                        ? Map.of()
                        : consultaRepository
                            .findByAgendamentoAnimalIdInAndStatusOrderByDataHoraDesc(
                                    idsAnimais, Status.ATIVO)
                            .stream()
                            .collect(Collectors.groupingBy(
                                    c -> c.getAgendamento()
                                            .getAnimal().getId(),
                                    Collectors.mapping(
                                            this::toConsultaDTO,
                                            Collectors.toList())));

        List<Map<String, ?>> dados = animais.stream()
                .<Map<String, ?>>map(animal -> toAnimalDTO(
                        animal,
                        consultasPorAnimal.getOrDefault(
                                animal.getId(), List.of()))
                        .toMap())
                .toList();

        return gerarPdf(
                "animais_cliente",
                cliente.getNome(),
                dados);
    }

    private byte[] gerarPdf(
            String nomeRelatorio,
            String nomeCliente,
            List<Map<String, ?>> dados) {

        Map<String, Object> parametros = Map.of(
                "NOME_CLIENTE", nomeCliente,
                "SUBRELATORIO_CONSULTAS",
                JaspersoftUtil.carregarRelatorio(
                        "consultas_subrelatorio"));

        return JaspersoftUtil.gerarPdf(
                nomeRelatorio,
                parametros,
                new JRMapCollectionDataSource(dados));
    }

    private AnimalRelatorioDTO toAnimalDTO(
            Animal animal,
            List<ConsultaRelatorioDTO> consultas) {

        return new AnimalRelatorioDTO(
                animal.getId().toString(),
                texto(animal.getNome()),
                texto(animal.getEspecie()),
                texto(animal.getSexo()),
                animal.getPeso() == null
                        ? "Não informado"
                        : String.format(
                                PT_BR, "%.2f kg", animal.getPeso()),
                animal.getDataNascimento() == null
                        ? "Não informada"
                        : animal.getDataNascimento()
                                .format(FORMATO_DATA),
                consultas);
    }

    private ConsultaRelatorioDTO toConsultaDTO(
            Consulta consulta) {

        return new ConsultaRelatorioDTO(
                consulta.getDataHora().format(FORMATO_DATA_HORA),
                texto(consulta.getAgendamento()
                        .getVeterinario().getNome()),
                texto(consulta.getDiagnostico()),
                texto(consulta.getTratamento()));
    }

    private ProntuarioRelatorioDTO buscarProntuario(
            Long idAnimal) {

        return prontuarioRepository
                .findByAnimalIdAndStatusAndAnimalStatus(
                        idAnimal, Status.ATIVO, Status.ATIVO)
                .map(p -> new ProntuarioRelatorioDTO(
                        texto(p.getAlergias()),
                        texto(p.getDoencasPreExistentes()),
                        texto(p.getObservacoes())))
                .orElseGet(() -> new ProntuarioRelatorioDTO(
                        "Não informado",
                        "Não informado",
                        "Não informado"));
    }

    private void validarPapel(UsuarioAutenticado ator) {

        if (ator == null
                || (ator.getPermissao() != Permissao.CLIENTE
                && ator.getPermissao() != Permissao.VETERINARIO
                && ator.getPermissao() != Permissao.ADM)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN);
        }
    }

    private void validarAcesso(
            Long idDono, UsuarioAutenticado ator) {

        if (ator.getPermissao() == Permissao.CLIENTE
                && !Objects.equals(idDono, ator.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND);
        }
    }

    private String texto(String valor) {

        return valor == null || valor.isBlank()
                ? "Não informado"
                : valor;
    }
}