package com.example.trabalho.clinicaveterinaria.core.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import io.github.wimdeblauwe.htmx.spring.boot.mvc.HtmxRequest;

@Controller
public class HomeController {

    @GetMapping("/")
    public String index(HtmxRequest htmxRequest) {

        return htmxRequest.isHtmxRequest()
                ? "index :: conteudo"
                : "index";
    }
}