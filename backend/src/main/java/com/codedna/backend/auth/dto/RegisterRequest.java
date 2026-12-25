package com.codedna.backend.auth.dto;

import com.codedna.backend.auth.ValidBcryptPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request body for POST /api/v1/auth/register.
 * Intentionally excludes any "role" field so clients cannot self-assign ADMIN.
 */
public record RegisterRequest(
        @NotBlank(message = "Username is required.")
        @Size(min = 3, max = 50, message = "Username must be between 3 and 50 characters.")
        @Pattern(
                regexp = "^[a-zA-Z0-9._-]+$",
                message = "Username may only contain letters, numbers, '.', '_', and '-'.")
        String username,

        @NotBlank(message = "Email is required.")
        @Email(message = "Email must be a valid email address.")
        @Size(max = 255, message = "Email must be at most 255 characters.")
        String email,

        @ValidBcryptPassword
        String password,

        @NotBlank(message = "Full name is required.")
        @Size(min = 1, max = 120, message = "Full name must be between 1 and 120 characters.")
        String fullName
) {
}

