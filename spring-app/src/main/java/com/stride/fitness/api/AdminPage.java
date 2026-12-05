package com.stride.fitness.api;

import java.util.List;
import org.springframework.data.domain.Page;

public record AdminPage<T>(
    List<T> content,
    int number,
    int size,
    long totalElements,
    int totalPages,
    boolean first,
    boolean last
) {
    public static <T> AdminPage<T> from(Page<T> page) {
        return new AdminPage<>(
            page.getContent(),
            page.getNumber(),
            page.getSize(),
            page.getTotalElements(),
            page.getTotalPages(),
            page.isFirst(),
            page.isLast()
        );
    }
}
