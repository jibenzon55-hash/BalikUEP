package com.balikuep.item;

import java.util.List;

/** One page of search results. The first page is number 1. */
public record ItemPage(List<ItemResponse> items, int page, int totalPages, long totalItems) {
}
