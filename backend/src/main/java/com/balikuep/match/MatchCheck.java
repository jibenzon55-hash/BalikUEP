package com.balikuep.match;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Duration;
import java.time.Instant;

/**
 * The latest AI check of a post. It tells "nothing matches" apart from "the AI did not answer",
 * also after a restart.
 */
@Entity
@Table(name = "match_checks")
public class MatchCheck {

    public enum Status {
        RUNNING,
        DONE,
        FAILED
    }

    /** A check that runs longer than this was cut off, for example by a restart. */
    private static final Duration LOST_AFTER = Duration.ofMinutes(3);
    /** Leaves the AI alone for a moment after a failure. */
    private static final Duration RETRY_AFTER = Duration.ofMinutes(1);

    @Id
    private Long itemId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false)
    private Status status;

    /** Goes up with every check, so the result of an older check is ignored. */
    @Column(nullable = false)
    private int attempt;

    @Column(nullable = false)
    private Instant startedAt;

    protected MatchCheck() {
        // Needed by JPA
    }

    public MatchCheck(Long itemId) {
        this.itemId = itemId;
    }

    /** FAILED is also used when there is no check yet, so a later visit starts one. */
    public void next(Status status) {
        this.status = status;
        this.attempt++;
        this.startedAt = Instant.now();
    }

    public void finish(Status status) {
        this.status = status;
    }

    public boolean needsRetry() {
        return switch (status) {
            case DONE -> false;
            case RUNNING -> isOlderThan(LOST_AFTER);
            case FAILED -> isOlderThan(RETRY_AFTER);
        };
    }

    private boolean isOlderThan(Duration age) {
        return startedAt.plus(age).isBefore(Instant.now());
    }

    public Status getStatus() {
        return status;
    }

    public int getAttempt() {
        return attempt;
    }
}
