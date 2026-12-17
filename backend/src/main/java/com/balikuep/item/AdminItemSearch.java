package com.balikuep.item;

import jakarta.persistence.criteria.Predicate;
import jakarta.validation.constraints.Size;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/** The filters of the administrator's list. Without any, it has every post, also hidden and finished ones. */
public record AdminItemSearch(
        @Size(max = 100, message = "Use at most 100 characters.") String q,
        ItemType type,
        ItemStatus status,
        Boolean hidden) {

    Specification<Item> toSpecification() {
        return (item, query, cb) -> {
            List<Predicate> rules = new ArrayList<>(ItemSearch.containsWords(cb, item, q));
            if (type != null) {
                rules.add(cb.equal(item.get("type"), type));
            }
            if (status != null) {
                rules.add(cb.equal(item.get("status"), status));
            }
            if (hidden != null) {
                rules.add(cb.equal(item.get("hidden"), hidden));
            }
            return cb.and(rules.toArray(Predicate[]::new));
        };
    }
}
