package com.ejurevics.motolog.shared.pagination;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

/** Regras de paginação comuns a todas as listagens. */
public final class PageRequests {

    /** Usado em {@code @RequestParam(defaultValue = ...)}, que exige uma constante String. */
    public static final String DEFAULT_SIZE = "20";

    public static final int MAX_SIZE = 100;

    /** Mantém page * size dentro do limite de um int; acima dele o Spring Data falha ao montar a consulta. */
    public static final int MAX_PAGE = 1_000_000;

    private PageRequests() {
    }

    /** Cria a página com ordenação fixa. Tamanhos acima de {@value #MAX_SIZE} viram {@value #MAX_SIZE}. */
    public static PageRequest of(int page, int size, Sort sort) {
        return PageRequest.of(page, Math.min(size, MAX_SIZE), sort);
    }
}
