package com.balikuep.item;

import com.balikuep.match.MatchResponse;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * A post as JSON. Guests can see this, so it has no details about the person who posted it.
 * The verification question is filled in only for the owner and administrators (FR-4.2),
 * and the pending claims and AI matches only in My Posts.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ItemResponse(
        Long id, ItemType type, String title, String description, Long categoryId, String category,
        String location, LocalDate date, String photoUrl, ItemStatus status, boolean hidden,
        Instant createdAt, boolean mine, String verificationQuestion, Long pendingClaims,
        List<MatchResponse> matches) {

    /** The viewer's ID is null for a guest. */
    public static ItemResponse from(Item item, Long viewerId) {
        boolean mine = item.isOwnedBy(viewerId);
        return from(item, mine, mine, null, null);
    }

    /** Administrators need the question to judge the answers. */
    static ItemResponse forAdmin(Item item, Long adminId) {
        return from(item, item.isOwnedBy(adminId), true, null, null);
    }

    static ItemResponse forMyPosts(Item item, long pendingClaims, List<MatchResponse> matches) {
        return from(item, true, true, pendingClaims, matches);
    }

    private static ItemResponse from(Item item, boolean mine, boolean showQuestion, Long pendingClaims,
                                     List<MatchResponse> matches) {
        return new ItemResponse(
                item.getId(), item.getType(), item.getTitle(), item.getDescription(),
                item.getCategory().getId(), item.getCategory().getName(),
                item.getLocation(), item.getItemDate(), item.getPhotoUrl(), item.getStatus(), item.isHidden(),
                item.getCreatedAt(), mine, showQuestion ? item.getVerificationQuestion() : null,
                pendingClaims, matches);
    }
}
