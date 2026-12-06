package com.example.trabalho.clinicaveterinaria.core.security;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import io.github.wimdeblauwe.htmx.spring.boot.mvc.HtmxRequest;

@Controller
public class LoginController {

    @GetMapping("/login")
    public String login(HtmxRequest htmxRequest) {
        return htmxRequest.isHtmxRequest() ? "login :: formulario" : "login";
    }
}
