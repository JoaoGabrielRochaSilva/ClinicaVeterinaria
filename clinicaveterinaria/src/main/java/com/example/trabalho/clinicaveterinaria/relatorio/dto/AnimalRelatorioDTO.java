package com.example.trabalho.clinicaveterinaria.relatorio.dto;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public record AnimalRelatorioDTO(
        String id,
        String nome,
        String especie,
        String sexo,
        String peso,
        String dataNascimento,
        List<ConsultaRelatorioDTO> consultas) {

    public Map<String, Object> toMap() {

        Map<String, Object> dados = new HashMap<>();

        dados.put("id", id);
        dados.put("nome", nome);
        dados.put("especie", especie);
        dados.put("sexo", sexo);
        dados.put("peso", peso);
        dados.put("dataNascimento", dataNascimento);

        dados.put("consultas", consultas.stream()
                .map(ConsultaRelatorioDTO::toMap)
                .toList());

        return dados;
    }
}