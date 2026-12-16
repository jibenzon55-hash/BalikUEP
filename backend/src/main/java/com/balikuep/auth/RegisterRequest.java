package com.balikuep.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Enter your full name.")
        @Size(max = 100, message = "Use at most 100 characters.")
        String fullName,

        @NotBlank(message = "Enter your email address.")
        @Email(regexp = "[^@\\s]+@[^@\\s]+\\.[^@\\s]+", message = "Enter a valid email address.")
        @Size(max = 190, message = "Use at most 190 characters.")
        String email,

        @NotNull(message = "Enter your contact number.")
        @Pattern(regexp = "\\+?[0-9][0-9 -]{5,17}[0-9]", message = "Enter a valid number, such as 0917 123 4567.")
        @Size(max = 20, message = "Use at most 20 characters.")
        String contactNumber,

        @NotNull(message = "Enter a password.")
        @Size(min = 8, message = "Use at least 8 characters.")
        String password) {

    /** Spaces around the text are easy to type by accident, especially on phones. */
    public RegisterRequest {
        fullName = trim(fullName);
        email = trim(email);
        contactNumber = trim(contactNumber);
    }

    private static String trim(String text) {
        return text == null ? null : text.trim();
    }

    /** Keeps the password out of logs. */
    @Override
    public String toString() {
        return "RegisterRequest[email=" + email + "]";
    }
}
