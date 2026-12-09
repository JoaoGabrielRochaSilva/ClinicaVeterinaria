package com.example.trabalho.clinicaveterinaria.usuario.dto;

import com.example.trabalho.clinicaveterinaria.core.validation.TwoEqualAttributes;
import com.example.trabalho.clinicaveterinaria.core.validation.ValidPassword;

import jakarta.validation.constraints.NotBlank;

@TwoEqualAttributes(
    attribute1 = "novaSenha",
    attribute2 = "confirmacaoSenha",
    message = "As senhas informadas não coincidem"
)
public record TrocaSenhaRequest(

    @NotBlank(message = "A senha atual é obrigatória")
    String senhaAtual,

    @NotBlank(message = "A nova senha é obrigatória")
    @ValidPassword
    String novaSenha,

    @NotBlank(message = "A confirmação da senha é obrigatória")
    String confirmacaoSenha

) {
    @Override
    public String toString() {
        return "TrocaSenhaRequest[PROTEGIDO]";
    }
}