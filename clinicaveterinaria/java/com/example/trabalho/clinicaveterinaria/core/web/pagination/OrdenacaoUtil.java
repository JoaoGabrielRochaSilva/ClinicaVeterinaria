package com.example.trabalho.clinicaveterinaria.core.web.pagination;

import java.util.List;
import java.util.Set;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class OrdenacaoUtil {

    private OrdenacaoUtil() {
    }

    public static Pageable restringir(Pageable pageable, Sort padrao, String... propriedadesPermitidas) {
        Set<String> permitidas = Set.of(propriedadesPermitidas);

        List<Sort.Order> validas = pageable.getSort().stream()
                .filter(order -> permitidas.contains(order.getProperty()))
                .toList();

        Sort sort = validas.isEmpty() ? padrao : Sort.by(validas);

        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
    }
}