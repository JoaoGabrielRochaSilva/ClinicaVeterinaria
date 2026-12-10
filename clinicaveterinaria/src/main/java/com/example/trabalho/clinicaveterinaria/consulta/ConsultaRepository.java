package com.example.trabalho.clinicaveterinaria.consulta;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;

import com.example.trabalho.clinicaveterinaria.common.enums.Status;

public interface ConsultaRepository extends JpaRepository<Consulta, Long>, JpaSpecificationExecutor<Consulta> {
    Optional<Consulta> findByIdAndStatus(Long id, Status status);

    @EntityGraph(attributePaths = {
        "agendamento",
        "agendamento.veterinario"
    })
    List<Consulta> findByAgendamentoAnimalIdAndStatusOrderByDataHoraDesc(Long idAnimal, Status status);

    @EntityGraph(attributePaths = {
        "agendamento",
        "agendamento.animal",
        "agendamento.veterinario"
    })
    List<Consulta> findByAgendamentoAnimalIdInAndStatusOrderByDataHoraDesc(List<Long> idsAnimais, Status status);
}