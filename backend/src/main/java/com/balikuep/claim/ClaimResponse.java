package com.balikuep.claim;

import com.balikuep.item.Item;
import com.balikuep.item.ItemStatus;
import com.balikuep.user.User;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

/**
 * A claim as JSON, for its claimant, the finder, and administrators only (FR-4.2).
 * "finder" and "claimant" are missing until the viewer may see those contact details (FR-4.4).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ClaimResponse(
        Long id, ClaimedItem item, String answer, ClaimStatus status, String reason,
        Instant createdAt, Instant decidedAt, boolean mine, Contact finder, Contact claimant) {

    public record ClaimedItem(Long id, String title, String photoUrl, ItemStatus status, boolean hidden) {

        /** The photo of a hidden post stays hidden. */
        static ClaimedItem from(Item item) {
            return new ClaimedItem(item.getId(), item.getTitle(), item.isHidden() ? null : item.getPhotoUrl(),
                    item.getStatus(), item.isHidden());
        }
    }

    public record Contact(String fullName, String email, String contactNumber) {

        static Contact from(User user) {
            return new Contact(user.getFullName(), user.getEmail(), user.getContactNumber());
        }
    }

    static ClaimResponse forClaimant(Claim claim) {
        return from(claim, true, claim.getStatus().sharesContacts(), false);
    }

    static ClaimResponse forFinder(Claim claim) {
        return from(claim, false, false, claim.getStatus().sharesContacts());
    }

    /** Administrators always see both people. */
    static ClaimResponse forAdmin(Claim claim, Long adminId) {
        return from(claim, claim.isBy(adminId), true, true);
    }

    private static ClaimResponse from(Claim claim, boolean mine, boolean showFinder, boolean showClaimant) {
        return new ClaimResponse(
                claim.getId(), ClaimedItem.from(claim.getItem()), claim.getAnswer(), claim.getStatus(),
                claim.getDecisionReason(), claim.getCreatedAt(), claim.getDecidedAt(), mine,
                showFinder ? Contact.from(claim.getItem().getOwner()) : null,
                showClaimant ? Contact.from(claim.getClaimant()) : null);
    }
}
