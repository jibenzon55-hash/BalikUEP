package com.balikuep.common;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;

/** One page of a long list, for administrators. The first page is number 1. */
public record PageResponse<T>(List<T> items, int page, int totalPages, long totalItems) {

    private static final int PAGE_SIZE = 12;
    /** Keeps a made-up page number from overflowing the query. */
    private static final int LAST_PAGE = 1_000_000;

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber() + 1, page.getTotalPages(),
                page.getTotalElements());
    }

    /** Asks the database for one page, with the newest rows first. */
    public static PageRequest newestFirst(int page) {
        return PageRequest.of(Math.clamp(page, 1, LAST_PAGE) - 1, PAGE_SIZE,
                Sort.by(Sort.Direction.DESC, "createdAt", "id"));
    }
}
