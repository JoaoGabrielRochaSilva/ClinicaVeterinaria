package com.example.trabalho.clinicaveterinaria.agendamento.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.validation.constraints.NotNull;

public record AgendamentoRemarcarRequest(
    @NotNull (message = "Informe uma data válida")
    LocalDate data,
    @NotNull (message = "Informe uma hora válida")
    LocalTime hora
) {
}