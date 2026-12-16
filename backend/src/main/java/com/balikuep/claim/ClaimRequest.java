package com.balikuep.claim;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClaimRequest(
        @NotBlank(message = "Answer the question.")
        @Size(max = 500, message = "Use at most 500 characters.")
        String answer) {

    public ClaimRequest {
        answer = answer == null ? null : answer.trim();
    }
}
