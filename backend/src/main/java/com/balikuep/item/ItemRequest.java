package com.balikuep.item;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** The text fields of the post form. The photo is sent next to them. */
public record ItemRequest(
        @NotNull(message = "Choose lost or found.")
        ItemType type,

        @NotBlank(message = "Enter a title.")
        @Size(max = 120, message = "Use at most 120 characters.")
        String title,

        @NotBlank(message = "Describe the item.")
        @Size(max = 2000, message = "Use at most 2000 characters.")
        String description,

        @NotNull(message = "Choose a category.")
        Long categoryId,

        @NotBlank(message = "Enter a place.")
        @Size(max = 120, message = "Use at most 120 characters.")
        String location,

        @NotNull(message = "Enter the date.")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate date,

        @Size(max = 255, message = "Use at most 255 characters.")
        String verificationQuestion) {

    public ItemRequest {
        title = clean(title);
        description = clean(description);
        location = clean(location);
        verificationQuestion = clean(verificationQuestion);
    }

    /** Browsers send each line break as two characters, which would count twice in the length limit. */
    private static String clean(String text) {
        return text == null ? null : text.replace("\r\n", "\n").trim();
    }
}
