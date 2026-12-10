package com.example.trabalho.clinicaveterinaria.relatorio;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import com.example.trabalho.clinicaveterinaria.core.security.UsuarioAutenticado;

import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/relatorios")
@RequiredArgsConstructor
public class RelatoriosController {

    private final RelatoriosService relatoriosService;

    @GetMapping("/animais/{id}")
    public ResponseEntity<byte[]> animal(
            @PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado ator) {

        byte[] pdf = relatoriosService
                .gerarRelatorioAnimal(id, ator);

        return respostaPdf(
                pdf, "animal-" + id + ".pdf");
    }

    @GetMapping("/clientes/{id}")
    public ResponseEntity<byte[]> cliente(
            @PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado ator) {

        byte[] pdf = relatoriosService
                .gerarRelatorioCliente(id, ator);

        return respostaPdf(
                pdf, "animais-cliente-" + id + ".pdf");
    }

    @GetMapping("/meus-animais")
    public ResponseEntity<byte[]> meusAnimais(
            @AuthenticationPrincipal UsuarioAutenticado ator) {

        byte[] pdf = relatoriosService
                .gerarRelatorioCliente(ator.getId(), ator);

        return respostaPdf(pdf, "meus-animais.pdf");
    }

    private ResponseEntity<byte[]> respostaPdf(
            byte[] pdf, String nomeArquivo) {

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + nomeArquivo + "\"")
                .cacheControl(CacheControl.noStore())
                .body(pdf);
    }
}