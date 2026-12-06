package com.example.trabalho.clinicaveterinaria.core.security;

import java.io.Console;
import java.util.Scanner;

// Utilitário para gerar o hash da senha do primeiro ADM. Não faz parte da aplicação.
// O hash sai no mesmo formato do login ({argon2}...). Nunca versione senha nem hash.
public final class GeradorSenha {

    private GeradorSenha() {
    }

    public static void main(String[] args) {
        String senha;
        Console console = System.console();
        if (console != null) {
            senha = new String(console.readPassword("Senha: "));
        } else {
            System.out.print("Senha: ");
            senha = new Scanner(System.in).nextLine();
        }
        System.out.println(SecurityConfig.criarEncoder().encode(senha));
    }
}
