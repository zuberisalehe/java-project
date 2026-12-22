package com.eventplanner.guest.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Validated request payload for adding or updating a guest on an event.
 *
 * @param fullName  guest display name (required, max 120 chars)
 * @param phone     optional Tanzanian mobile number
 * @param email     optional email address
 * @param partySize invited headcount (1 to 20, defaults to 1 when null)
 */
public record GuestRequest(
        @NotBlank(message = "Guest name is required")
        @Size(max = 120, message = "Guest name must not exceed 120 characters")
        String fullName,

        @Pattern(regexp = "^$|^(?:\\+255|0)[67]\\d{8}$",
                message = "Phone must be a valid Tanzanian mobile number (+2556/7XXXXXXXX or 06/7XXXXXXXX)")
        String phone,

        @Email(message = "Please provide a valid email address")
        @Size(max = 150, message = "Email must not exceed 150 characters")
        String email,

        @Min(value = 1, message = "Party size must be at least 1")
        @Max(value = 20, message = "Party size must not exceed 20")
        Integer partySize
) {
}
