package com.expensetracker.common;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

public record PageView<T>(List<T> items, int page, int size, long totalItems, int totalPages) {
    public static <S, T> PageView<T> of(Page<S> source, Function<S, T> mapper) {
        return new PageView<>(source.getContent().stream().map(mapper).toList(),
            source.getNumber(), source.getSize(), source.getTotalElements(), source.getTotalPages());
    }
}
