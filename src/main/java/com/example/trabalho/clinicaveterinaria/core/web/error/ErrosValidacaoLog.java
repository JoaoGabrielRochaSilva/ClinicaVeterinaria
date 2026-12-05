package com.example.trabalho.clinicaveterinaria.core.web.error;

import java.util.stream.Collectors;

import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;

public final class ErrosValidacaoLog {

    private ErrosValidacaoLog() {
    }

    // Só campo e código do erro; nunca o valor rejeitado
    public static String resumir(BindingResult resultado) {
        return resultado.getAllErrors().stream()
            .map(erro -> (erro instanceof FieldError campo ? campo.getField() : erro.getObjectName())
                + ":" + erro.getCode())
            .collect(Collectors.joining(", "));
    }
}
