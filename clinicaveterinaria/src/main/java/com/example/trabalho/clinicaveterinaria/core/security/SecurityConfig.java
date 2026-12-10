package com.example.trabalho.clinicaveterinaria.core.security;
 
import java.net.URI;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;
 
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.MissingCsrfTokenException;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.RequestCache;
import org.springframework.security.web.savedrequest.SavedRequest;
 
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
 
@Configuration
public class SecurityConfig {
 
    private static final String LOGIN = "/login";
 
    @Bean
    public PasswordEncoder passwordEncoder() {
        return criarEncoder();
    }
 
    public static PasswordEncoder criarEncoder() {
        Map<String, PasswordEncoder> encoders = Map.of(
            "argon2", Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8());
 
        DelegatingPasswordEncoder encoder = new DelegatingPasswordEncoder("argon2", encoders);
 
        // Hash sem prefixo (senha antiga em texto puro) não derruba o login com 500: só não confere
        encoder.setDefaultPasswordEncoderForMatches(new PasswordEncoder() {
            @Override
            public String encode(CharSequence rawPassword) {
                throw new UnsupportedOperationException();
            }
 
            @Override
            public boolean matches(CharSequence rawPassword, String encodedPassword) {
                return false;
            }
        });
        return encoder;
    }
 
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        RequestCache requestCache = requestCacheSemHtmx();
 
        http
            .authorizeHttpRequests(a -> a
                .requestMatchers(LOGIN, "/error", "/css/**", "/js/**", "/images/**", "/fonts/**").permitAll()
                
                // Conta: todos os papéis podem alterar a própria senha
                .requestMatchers(HttpMethod.GET, "/conta/senha").hasAnyRole("CLIENTE", "VETERINARIO", "ADM")
                .requestMatchers(HttpMethod.PUT, "/conta/senha").hasAnyRole("CLIENTE", "VETERINARIO", "ADM")

                .requestMatchers("/conta/**").denyAll()

                // Usuários: o combobox é dos três papéis (o conteúdo é restrito no UsuarioService); o resto é só do ADM
                .requestMatchers(HttpMethod.GET, "/usuarios/pesquisar").hasAnyRole("CLIENTE", "VETERINARIO", "ADM")
                .requestMatchers("/usuarios", "/usuarios/**").hasRole("ADM")
 
                // Animais: qualquer papel consulta; só o CLIENTE cadastra, edita e remove
                .requestMatchers(HttpMethod.GET, "/animais", "/animais/pesquisar").authenticated()
                .requestMatchers("/animais", "/animais/**").hasRole("CLIENTE")
 
                // Prontuários: qualquer papel consulta; só o VETERINARIO altera
                .requestMatchers(HttpMethod.PUT, "/prontuarios/*").hasRole("VETERINARIO")
                .requestMatchers(HttpMethod.GET, "/prontuarios", "/prontuarios/**").authenticated()
 
                // Agendamentos: qualquer papel consulta; cancela CLIENTE e VETERINARIO; o resto é do CLIENTE
                .requestMatchers(HttpMethod.GET, "/agendamentos").authenticated()
                .requestMatchers(HttpMethod.PUT, "/agendamentos/*/cancelar").hasAnyRole("CLIENTE", "VETERINARIO")
                .requestMatchers("/agendamentos", "/agendamentos/**").hasRole("CLIENTE")
 
                // Consultas: qualquer papel consulta; atender, editar e excluir só o VETERINARIO
                .requestMatchers(HttpMethod.GET, "/consultas").authenticated()
                .requestMatchers("/consultas", "/consultas/**").hasRole("VETERINARIO")

                // Relatórios individuais
                .requestMatchers(HttpMethod.GET, "/relatorios/animais/*").hasAnyRole("CLIENTE", "VETERINARIO", "ADM")

                // Relatório de um cliente selecionado
                .requestMatchers(HttpMethod.GET, "/relatorios/clientes/*").hasAnyRole("VETERINARIO", "ADM")

                // Relatório dos próprios animais
                .requestMatchers(HttpMethod.GET, "/relatorios/meus-animais").hasRole("CLIENTE")

                .requestMatchers("/relatorios/**").denyAll()
 
                .anyRequest().authenticated())
            .formLogin(f -> f
                .loginPage(LOGIN)
                .loginProcessingUrl(LOGIN)
                .usernameParameter("email")
                .passwordParameter("senha")
                .successHandler(loginSucesso(requestCache))
                .failureUrl("/login?erro"))
            .logout(l -> l
                .logoutUrl("/logout")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .logoutSuccessHandler(logoutSucesso()))
            .requestCache(rc -> rc.requestCache(requestCache))
            .exceptionHandling(e -> e
                .authenticationEntryPoint(pontoEntrada())
                .accessDeniedHandler(acessoNegado()))
            .addFilterAfter(new CsrfTokenHeaderFilter(), CsrfFilter.class);
 
        return http.build();
    }
 
    private static boolean isHtmx(HttpServletRequest request) {
        return "true".equalsIgnoreCase(request.getHeader("HX-Request"));
    }
 
    // Só GETs de página inteira viram "destino pós-login" (combobox e outros fragmentos, não).
    // Requisições automáticas do navegador (favicon, DevTools) também não podem virar destino.
    private RequestCache requestCacheSemHtmx() {
        HttpSessionRequestCache cache = new HttpSessionRequestCache();
        cache.setRequestMatcher(request -> {
            String caminho = request.getRequestURI();
            return "GET".equals(request.getMethod())
                && !isHtmx(request)
                && !caminho.startsWith("/error")
                && !caminho.startsWith("/.well-known")
                && !caminho.equals("/favicon.ico");
        });
        return cache;
    }
 
    private static void irParaLogin(HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setHeader("HX-Redirect", LOGIN);
    }
 
    // Sem sessão: htmx recebe HX-Redirect (recarga no login); navegação comum, redirect normal
    private AuthenticationEntryPoint pontoEntrada() {
        AuthenticationEntryPoint padrao = new LoginUrlAuthenticationEntryPoint(LOGIN);
        return (request, response, ex) -> {
            if (isHtmx(request)) {
                irParaLogin(response);
            } else {
                padrao.commence(request, response, ex);
            }
        };
    }
 
    // 403 comum usa a página error/403; token CSRF ausente = sessão expirada, volta ao login
    private AccessDeniedHandler acessoNegado() {
        AccessDeniedHandler padrao = new AccessDeniedHandlerImpl();
        return (request, response, ex) -> {
            if (ex instanceof MissingCsrfTokenException) {
                if (isHtmx(request)) {
                    irParaLogin(response);
                } else {
                    response.sendRedirect(request.getContextPath() + LOGIN);
                }
            } else {
                padrao.handle(request, response, ex);
            }
        };
    }
 
    private AuthenticationSuccessHandler loginSucesso(RequestCache requestCache) {
        SavedRequestAwareAuthenticationSuccessHandler padrao = new SavedRequestAwareAuthenticationSuccessHandler();
        padrao.setRequestCache(requestCache);
 
        return (request, response, authentication) -> {
            if (!isHtmx(request)) {
                padrao.onAuthenticationSuccess(request, response, authentication);
                return;
            }
            SavedRequest salvo = requestCache.getRequest(request, response);
            requestCache.removeRequest(request, response);
            response.setStatus(HttpServletResponse.SC_OK);
            response.setHeader("HX-Redirect", destinoSeguro(salvo));
        };
    }
 
    private LogoutSuccessHandler logoutSucesso() {
        return (request, response, authentication) -> {
            if (isHtmx(request)) {
                response.setStatus(HttpServletResponse.SC_OK);
                response.setHeader("HX-Redirect", "/login?logout");
            } else {
                response.sendRedirect(request.getContextPath() + "/login?logout");
            }
        };
    }
 
    // Só caminho + query, nunca URL absoluta; qualquer dúvida cai na home
    private static String destinoSeguro(SavedRequest salvo) {
        if (salvo == null) {
            return "/";
        }
        try {
            URI uri = URI.create(salvo.getRedirectUrl());
            String caminho = uri.getRawPath();
            if (caminho == null || !caminho.startsWith("/") || caminho.startsWith("//")
                    || caminho.startsWith(LOGIN)) {
                return "/";
            }
            String query = semParametroContinue(uri.getRawQuery());
            return query.isEmpty() ? caminho : caminho + "?" + query;
        } catch (IllegalArgumentException e) {
            return "/";
        }
    }
 
    // O Spring pode acrescentar "continue" à URL salva; não queremos isso na barra de endereço
    private static String semParametroContinue(String query) {
        if (query == null) {
            return "";
        }
        return Arrays.stream(query.split("&"))
            .filter(p -> !p.isEmpty() && !p.equals("continue") && !p.startsWith("continue="))
            .collect(Collectors.joining("&"));
    }
}
 