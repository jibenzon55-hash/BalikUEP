package com.balikuep.claim;

import com.balikuep.item.Item;
import com.balikuep.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

/** A request by a user to receive a found item. */
@Entity
@Table(name = "claims")
public class Claim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", updatable = false)
    private Item item;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "claimant_id", updatable = false)
    private User claimant;

    /** The person behind the latest decision. Null if there is none, or if the system rejected the claim. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decided_by_id")
    private User decidedBy;

    @Column(nullable = false, updatable = false)
    private String answer;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false)
    private ClaimStatus status = ClaimStatus.PENDING;

    private String decisionReason;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    private Instant decidedAt;

    protected Claim() {
        // Needed by JPA
    }

    public Claim(Item item, User claimant, String answer) {
        this.item = item;
        this.claimant = claimant;
        this.answer = answer;
    }

    /** Only a rejection has a reason. */
    public void decide(ClaimStatus status, User decidedBy, String reason) {
        this.status = status;
        this.decidedBy = decidedBy;
        this.decisionReason = reason;
        this.decidedAt = Instant.now();
    }

    public boolean isBy(Long userId) {
        return claimant.getId().equals(userId);
    }

    public Long getId() {
        return id;
    }

    public Item getItem() {
        return item;
    }

    public User getClaimant() {
        return claimant;
    }

    public String getAnswer() {
        return answer;
    }

    public ClaimStatus getStatus() {
        return status;
    }

    public String getDecisionReason() {
        return decisionReason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getDecidedAt() {
        return decidedAt;
    }
}
