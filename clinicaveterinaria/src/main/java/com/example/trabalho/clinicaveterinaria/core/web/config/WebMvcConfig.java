package com.example.trabalho.clinicaveterinaria.core.web.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import io.github.wimdeblauwe.htmx.spring.boot.mvc.HtmxViewResolver;
import com.example.trabalho.clinicaveterinaria.core.web.interceptor.NotificacaoHeaderInterceptor;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.function.Function;

import org.springframework.core.convert.converter.Converter;
import org.springframework.format.FormatterRegistry;


@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private NotificacaoHeaderInterceptor notificacaoInterceptor;

    public WebMvcConfig(NotificacaoHeaderInterceptor notificacaoInterceptor) {
        this.notificacaoInterceptor = notificacaoInterceptor;
    }

    @Override
    public void addFormatters(FormatterRegistry registry) {
        registry.addConverter(String.class, LocalDate.class, tolerante(LocalDate::parse));
        registry.addConverter(String.class, LocalTime.class, tolerante(LocalTime::parse));
    }

    // Texto vazio ou ilegível vira null. O @NotNull do DTO mostra a mensagem no campo
    private <T> Converter<String, T> tolerante(Function<String, T> leitor) {
        return texto -> {
            if (texto.isBlank()) {
                return null;
            }
            try {
                return leitor.apply(texto.trim());
            } catch (DateTimeParseException e) {
                return null;
            }
        };
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(notificacaoInterceptor);
    }

    @Bean
    public HtmxViewResolver htmxViewResolver() {
        HtmxViewResolver resolver = new HtmxViewResolver();
        resolver.setOrder(Ordered.LOWEST_PRECEDENCE - 10);
        return resolver;
    }

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/").setViewName("index");
    }
        
}