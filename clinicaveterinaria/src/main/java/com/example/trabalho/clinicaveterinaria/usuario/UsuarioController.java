package com.example.trabalho.clinicaveterinaria.usuario;

import com.example.trabalho.clinicaveterinaria.core.web.error.ErrosValidacaoLog;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.SortDefault;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.trabalho.clinicaveterinaria.common.enums.Permissao;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.example.trabalho.clinicaveterinaria.core.security.UsuarioAutenticado;
import com.example.trabalho.clinicaveterinaria.common.exception.RegraDeNegocioException;
import com.example.trabalho.clinicaveterinaria.core.web.notification.NotificacaoSweetAlert2;
import com.example.trabalho.clinicaveterinaria.core.web.notification.TipoNotificacaoSweetAlert2;
import com.example.trabalho.clinicaveterinaria.core.web.pagination.OrdenacaoUtil;
import com.example.trabalho.clinicaveterinaria.core.web.pagination.PageWrapper;
import com.example.trabalho.clinicaveterinaria.usuario.dto.UsuarioCreateRequest;
import com.example.trabalho.clinicaveterinaria.usuario.dto.UsuarioResponse;
import com.example.trabalho.clinicaveterinaria.usuario.dto.UsuarioSearchRequest;
import com.example.trabalho.clinicaveterinaria.usuario.dto.UsuarioUpdateRequest;
import com.example.trabalho.clinicaveterinaria.usuario.dto.TrocaSenhaRequest;
import org.springframework.web.bind.annotation.ModelAttribute;

import io.github.wimdeblauwe.htmx.spring.boot.mvc.HtmxRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Controller
@AllArgsConstructor
public class UsuarioController {

        private final UsuarioService usuarioService;

        @GetMapping("/usuarios")
        public String pesquisar(
                        UsuarioSearchRequest form,
                        Model model,
                        @PageableDefault(size = 7) @SortDefault(sort = "id", direction = Sort.Direction.ASC) Pageable pageable,
                        HttpServletRequest request,
                        HtmxRequest htmxRequest) {

                Pageable pageableSeguro = OrdenacaoUtil.restringir(pageable, Sort.by("id"), "id", "nome");
                Page<UsuarioResponse> pagina = usuarioService.pesquisar(form, pageableSeguro);

                log.info("Usuários encontrados: {}", pagina.getNumberOfElements());

                PageWrapper<UsuarioResponse> paginaWrapper = new PageWrapper<>(pagina, request);

                model.addAttribute("pagina", paginaWrapper);

                return htmxRequest.isHtmxRequest()
                                ? "usuarios/list :: conteudo"
                                : "usuarios/list";
        }

        @GetMapping("/usuarios/nova")
        public String abrirFormulario(
                        UsuarioCreateRequest request,
                        Model model,
                        HtmxRequest htmxRequest) {

                model.addAttribute("usuarioCreateRequest", request);

                return htmxRequest.isHtmxRequest()
                                ? "usuarios/create :: formulario"
                                : "usuarios/create";
        }

        @GetMapping("/usuarios/pesquisar")
        public String pesquisarPorPermissao(
                        @RequestParam(defaultValue = "") String termoBusca,
                        @RequestParam Permissao permissao,
                        @AuthenticationPrincipal UsuarioAutenticado ator,
                        Model model) {

                log.debug("Busca de usuários ({})", permissao);

                List<UsuarioResponse> usuarios = usuarioService.buscarPeloNome(termoBusca, permissao, ator);

                log.debug("Quantidade de usuários encontrados: {}", usuarios.size());

                model.addAttribute("usuarios", usuarios);

                return "usuarios/fragments/list_li :: lista";
        }

        @PostMapping("/usuarios")
        public String cadastrar(
                        @Valid UsuarioCreateRequest request,
                        BindingResult resultado,
                        RedirectAttributes atributos,
                        HtmxRequest htmxRequest) {

                if (resultado.hasErrors()) {
                        log.info("O usuário recebido para cadastrar não é válido. Erros: {}",
                                        ErrosValidacaoLog.resumir(resultado));

                        return htmxRequest.isHtmxRequest()
                                        ? "usuarios/create :: formulario"
                                        : "usuarios/create";
                }

                usuarioService.salvar(request);

                notificarSucesso(atributos, "Usuário cadastrado com sucesso!");

                return voltarParaLista(htmxRequest);
        }

        @GetMapping("/usuarios/{id}/editar")
        public String abrirFormularioEdicao(
                        @PathVariable Long id,
                        Model model,
                        HtmxRequest htmxRequest) {

                UsuarioResponse usuario = usuarioService.buscarPorId(id);

                model.addAttribute("usuario", usuario);
                model.addAttribute("usuarioUpdateRequest",
                                new UsuarioUpdateRequest(usuario.nome(), usuario.email()));

                return htmxRequest.isHtmxRequest()
                                ? "usuarios/edit :: formulario"
                                : "usuarios/edit";
        }

        @PutMapping("/usuarios/{id}")
        public String atualizar(
                        @PathVariable Long id,
                        @Valid UsuarioUpdateRequest request,
                        BindingResult resultado,
                        Model model,
                        RedirectAttributes atributos,
                        HtmxRequest htmxRequest) {

                if (resultado.hasErrors()) {
                        log.info("O usuário recebido para atualização não é válido: {}",
                                        ErrosValidacaoLog.resumir(resultado));
                } else {
                        try {
                                usuarioService.atualizar(id, request);

                                notificarSucesso(atributos, "Usuário atualizado com sucesso!");

                                return voltarParaLista(htmxRequest);
                        } catch (RegraDeNegocioException e) {
                                log.info("Regra de negócio violada ao atualizar usuário: {}", e.getMessage());
                                resultado.rejectValue(e.getCampo(), "regraDeNegocio", e.getMessage());
                        }
                }

                model.addAttribute("usuario", usuarioService.buscarPorId(id));

                return htmxRequest.isHtmxRequest()
                                ? "usuarios/edit :: formulario"
                                : "usuarios/edit";
        }

        @GetMapping("/conta/senha")
        public String abrirFormularioTrocaSenha(
                        Model model,
                        HtmxRequest htmxRequest) {

                model.addAttribute(
                                "trocaSenhaRequest",
                                new TrocaSenhaRequest(null, null, null));

                return htmxRequest.isHtmxRequest()
                                ? "usuarios/trocar-senha :: formulario"
                                : "usuarios/trocar-senha";
        }

        @PutMapping("/conta/senha")
        public String trocarSenha(
                        @Valid @ModelAttribute("trocaSenhaRequest") TrocaSenhaRequest request,
                        BindingResult resultado,
                        @AuthenticationPrincipal UsuarioAutenticado ator,
                        RedirectAttributes atributos,
                        HtmxRequest htmxRequest) {

                if (resultado.hasErrors()) {
                        log.info("Solicitação de troca de senha inválida: {}",ErrosValidacaoLog.resumir(resultado));
                } else {

                        try {

                                usuarioService.trocarSenha(request, ator);

                                notificarSucesso(atributos, "Senha alterada com sucesso!");

                                return htmxRequest.isHtmxRequest()
                                                ? "redirect:htmx:location:/"
                                                : "redirect:/";

                        } catch (RegraDeNegocioException e) {

                                resultado.rejectValue(
                                                e.getCampo(),
                                                "regraDeNegocio",
                                                e.getMessage());
                        }
                }

                return htmxRequest.isHtmxRequest()
                                ? "usuarios/trocar-senha :: formulario"
                                : "usuarios/trocar-senha";
        }

        @DeleteMapping("/usuarios/{id}")
        public String remover(
                        @PathVariable Long id,
                        @AuthenticationPrincipal UsuarioAutenticado usuarioLogado,
                        RedirectAttributes atributos,
                        HtmxRequest htmxRequest) {

                try {
                        usuarioService.remover(id, usuarioLogado.getId());
                } catch (RegraDeNegocioException e) {
                        log.info("Regra de negócio violada ao remover usuário: {}", e.getMessage());
                        atributos.addFlashAttribute(
                                        "notificacaoSA2",
                                        new NotificacaoSweetAlert2(
                                                        e.getMessage(),
                                                        TipoNotificacaoSweetAlert2.ERROR,
                                                        4000));
                        return voltarParaLista(htmxRequest);
                }

                notificarSucesso(atributos, "Usuário removido com sucesso!");

                return voltarParaLista(htmxRequest);
        }

        private void notificarSucesso(RedirectAttributes atributos, String mensagem) {
                atributos.addFlashAttribute(
                                "notificacaoSA2",
                                new NotificacaoSweetAlert2(
                                                mensagem,
                                                TipoNotificacaoSweetAlert2.SUCCESS,
                                                4000));

                atributos.addFlashAttribute("mensagem", mensagem);
        }

        private String voltarParaLista(HtmxRequest htmxRequest) {
                return htmxRequest.isHtmxRequest()
                                ? "redirect:htmx:location:/usuarios"
                                : "redirect:/usuarios";
        }
}
