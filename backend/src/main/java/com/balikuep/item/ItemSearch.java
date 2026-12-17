package com.balikuep.item;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.validation.constraints.Size;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** The search words and filters of the home page (FR-3.1 and FR-3.2). All of them are optional. */
public record ItemSearch(
        @Size(max = 100, message = "Use at most 100 characters.") String q,
        ItemType type,
        Long category,
        @Size(max = 120, message = "Use at most 120 characters.") String location,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {

    /** Builds the WHERE part of the query. */
    Specification<Item> toSpecification() {
        return (item, query, cb) -> {
            List<Predicate> rules = new ArrayList<>();
            rules.add(cb.isFalse(item.get("hidden")));
            // Returned and resolved posts are finished, so they leave the board
            rules.add(item.get("status").in(ItemStatus.OPEN, ItemStatus.RESERVED));

            rules.addAll(containsWords(cb, item, q));
            if (type != null) {
                rules.add(cb.equal(item.get("type"), type));
            }
            if (category != null) {
                rules.add(cb.equal(item.get("category").get("id"), category));
            }
            if (StringUtils.hasText(location)) {
                rules.add(contains(cb, item, "location", location.trim()));
            }
            if (from != null) {
                rules.add(cb.greaterThanOrEqualTo(item.get("itemDate"), from));
            }
            if (to != null) {
                rules.add(cb.lessThanOrEqualTo(item.get("itemDate"), to));
            }
            return cb.and(rules.toArray(Predicate[]::new));
        };
    }

    /** Every word must appear, in the title or in the description. */
    static List<Predicate> containsWords(CriteriaBuilder cb, Root<Item> item, String words) {
        if (!StringUtils.hasText(words)) {
            return List.of();
        }
        return Arrays.stream(words.trim().split("\\s+"))
                .map(word -> cb.or(contains(cb, item, "title", word), contains(cb, item, "description", word)))
                .toList();
    }

    /** % and _ have a special meaning in LIKE, so a "!" in front makes them normal characters. */
    private static Predicate contains(CriteriaBuilder cb, Root<Item> item, String column, String text) {
        Expression<String> value = item.get(column);
        String escaped = text.replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return cb.like(value, "%" + escaped + "%", '!');
    }
}
