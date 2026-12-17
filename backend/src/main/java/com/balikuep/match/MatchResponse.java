package com.balikuep.match;

import com.balikuep.item.Item;
import com.balikuep.item.ItemResponse;
import com.balikuep.item.ItemType;
import com.fasterxml.jackson.annotation.JsonInclude;

/** The other post of a match. Posts shown without an answer from the AI have no score and reason. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record MatchResponse(Integer score, String reason, ItemResponse item) {

    /** For the owner of the post with this type. */
    static MatchResponse from(Match match, ItemType mine, Long viewerId) {
        Item other = mine == ItemType.LOST ? match.getFoundItem() : match.getLostItem();
        return new MatchResponse(match.getScore(), match.getReason(), ItemResponse.from(other, viewerId));
    }

    static MatchResponse summary(Item other, Long viewerId) {
        return new MatchResponse(null, null, ItemResponse.from(other, viewerId));
    }
}
