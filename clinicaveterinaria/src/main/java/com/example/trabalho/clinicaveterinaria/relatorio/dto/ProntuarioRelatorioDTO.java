package com.example.trabalho.clinicaveterinaria.relatorio.dto;

import java.util.Map;

public record ProntuarioRelatorioDTO(
        String alergias,
        String doencasPreexistentes,
        String observacoes) {

    public Map<String, Object> toMap() {

        return Map.of(
                "alergias", alergias,
                "doencasPreexistentes", doencasPreexistentes,
                "observacoes", observacoes);
    }
}