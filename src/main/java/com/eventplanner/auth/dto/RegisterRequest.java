package com.eventplanner.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * API registration payload adhering to PRD AUTH-01 validation rules.
 *
 * @param fullName user's full name (max 100 chars)
 * @param email    unique email address
 * @param phone    optional Tanzanian mobile number
 * @param password password (min 8 chars, at least 1 letter and 1 digit)
 */
public record RegisterRequest(
        @NotBlank(message = "Full name is required")
        @Size(max = 100, message = "Full name must not exceed 100 characters")
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Please provide a valid email address")
        @Size(max = 150, message = "Email must not exceed 150 characters")
        String email,

        @Pattern(regexp = "^$|^(?:\\+255|0)[67]\\d{8}$",
                message = "Phone must be a valid Tanzanian mobile number (+2556/7XXXXXXXX or 06/7XXXXXXXX)")
        String phone,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$",
                message = "Password must contain at least one letter and one digit")
        String password
) {
}
