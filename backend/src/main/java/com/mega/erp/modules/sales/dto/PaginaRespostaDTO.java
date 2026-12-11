package com.mega.erp.modules.sales.dto;

import org.springframework.data.domain.Page;

import java.util.List;

public record PaginaRespostaDTO<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {

    public static <T> PaginaRespostaDTO<T> from(Page<T> result) {
        return new PaginaRespostaDTO<>(
                result.getContent(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.isFirst(),
                result.isLast());
    }
}
