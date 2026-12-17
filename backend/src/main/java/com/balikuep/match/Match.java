package com.balikuep.match;

import com.balikuep.item.Item;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

/** A lost post and a found post that seem to describe the same item. Only a suggestion. */
@Entity
@Table(name = "matches")
public class Match {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lost_item_id", updatable = false)
    private Item lostItem;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "found_item_id", updatable = false)
    private Item foundItem;

    /** From 0 to 100. */
    @Column(nullable = false, updatable = false)
    private int score;

    @Column(nullable = false, updatable = false)
    private String reason;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Match() {
        // Needed by JPA
    }

    public Match(Item lostItem, Item foundItem, int score, String reason) {
        this.lostItem = lostItem;
        this.foundItem = foundItem;
        this.score = score;
        this.reason = reason;
    }

    public Item getLostItem() {
        return lostItem;
    }

    public Item getFoundItem() {
        return foundItem;
    }

    public int getScore() {
        return score;
    }

    public String getReason() {
        return reason;
    }
}
