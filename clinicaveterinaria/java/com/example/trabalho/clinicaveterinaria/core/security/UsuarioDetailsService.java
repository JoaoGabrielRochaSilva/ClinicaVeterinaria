package com.example.trabalho.clinicaveterinaria.core.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.trabalho.clinicaveterinaria.common.enums.Status;
import com.example.trabalho.clinicaveterinaria.usuario.Usuario;
import com.example.trabalho.clinicaveterinaria.usuario.UsuarioRepository;

import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class UsuarioDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        // Usuário INATIVO é tratado como inexistente: o login falha com a mesma
        // mensagem genérica e o Spring ainda faz o hash "de mentira" (anti timing attack)
        Usuario usuario = usuarioRepository.findByEmailAndStatus(email, Status.ATIVO)
            .orElseThrow(() -> new UsernameNotFoundException("Credenciais inválidas"));

        return new UsuarioAutenticado(
            usuario.getId(), usuario.getNome(), usuario.getEmail(),
            usuario.getSenha(), usuario.getPermissao());
    }
}
