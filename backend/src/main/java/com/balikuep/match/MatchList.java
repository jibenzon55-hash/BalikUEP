package com.balikuep.match;

import java.util.List;

/** What the owner of a post sees. "similar" is the fallback from the same category (FR-5.5). */
public record MatchList(Status status, List<MatchResponse> matches, List<MatchResponse> similar) {

    public enum Status {
        CHECKING,
        DONE,
        UNAVAILABLE;

        static Status of(MatchCheck check) {
            if (check == null) {
                return UNAVAILABLE;
            }
            return switch (check.getStatus()) {
                case RUNNING -> CHECKING;
                case DONE -> DONE;
                case FAILED -> UNAVAILABLE;
            };
        }
    }
}
