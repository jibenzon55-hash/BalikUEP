package com.balikuep.claim;

import java.util.Set;

/** A claim starts as PENDING, then becomes APPROVED or REJECTED. An approval ends as COMPLETED or CANCELLED. */
public enum ClaimStatus {
    PENDING,
    APPROVED,
    REJECTED,
    CANCELLED,
    COMPLETED;

    /** A person can have only one of these per item (FR-4.1). */
    public static final Set<ClaimStatus> ACTIVE = Set.of(PENDING, APPROVED);

    /** The finder and the claimant see each other's contact details (FR-4.4). */
    boolean sharesContacts() {
        return this == APPROVED || this == COMPLETED;
    }
}
