package com.balikuep.match;

import com.balikuep.item.Item;

import java.time.LocalDate;

/**
 * The only parts of a post that the AI may see (FR-5.2).
 * Never add names, contact details, or the verification question.
 */
public record Post(Long id, String title, String description, String location, LocalDate date) {

    static Post from(Item item) {
        return new Post(item.getId(), item.getTitle(), item.getDescription(), item.getLocation(), item.getItemDate());
    }
}
