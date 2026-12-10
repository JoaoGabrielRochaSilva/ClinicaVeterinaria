package com.example.trabalho.clinicaveterinaria.relatorio.dto;

import java.util.Map;

public record ConsultaRelatorioDTO(
        String dataHora,
        String nomeVeterinario,
        String diagnostico,
        String tratamento) {

    public Map<String, Object> toMap() {

        return Map.of(
                "dataHora", dataHora,
                "nomeVeterinario", nomeVeterinario,
                "diagnostico", diagnostico,
                "tratamento", tratamento);
    }
}