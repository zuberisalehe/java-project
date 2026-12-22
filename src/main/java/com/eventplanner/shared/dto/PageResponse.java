package com.eventplanner.shared.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Generic paginated response DTO wrapping slice metadata without exposing JPA internals.
 *
 * @param <T>           element DTO type
 * @param content       page items
 * @param page          zero-based page index
 * @param size          requested page size
 * @param totalElements total matching elements across all pages
 * @param totalPages    total available pages
 * @param last          whether this is the final page
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean last
) {
    /**
     * Converts a Spring Data {@link Page} into an immutable {@link PageResponse}.
     *
     * @param page Spring Data page
     * @param <T>  DTO element type
     * @return mapped {@link PageResponse}
     */
    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast()
        );
    }
}
