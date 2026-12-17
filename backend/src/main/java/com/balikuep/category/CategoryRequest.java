package com.balikuep.category;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank(message = "Enter a name.")
        @Size(max = 60, message = "Use at most 60 characters.")
        String name) {

    public CategoryRequest {
        name = name == null ? null : name.trim();
    }
}
