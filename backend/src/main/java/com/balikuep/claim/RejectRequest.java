package com.balikuep.claim;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectRequest(
        @NotBlank(message = "Enter a short reason.")
        @Size(max = 255, message = "Use at most 255 characters.")
        String reason) {

    public RejectRequest {
        reason = reason == null ? null : reason.trim();
    }
}
