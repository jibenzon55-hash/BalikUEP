package com.balikuep.admin;

/** The counts on the dashboard (FR-6.4). Hidden posts don't count as open, because nobody can find them. */
public record Stats(long openPosts, long pendingClaims, long returnedItems) {
}
