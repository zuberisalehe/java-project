package com.eventplanner.guest.dto;

import com.eventplanner.guest.entity.RsvpStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request payload for an organizer recording or updating a guest's RSVP manually
 * or for a guest submitting via the public RSVP link.
 *
 * @param status    RSVP status ({@code ATTENDING}, {@code DECLINED}, {@code MAYBE})
 * @param partySize optional updated party size (1-20, applied when {@code ATTENDING})
 * @param message   optional note to the host
 */
public record RsvpSubmitRequest(
        @NotNull(message = "RSVP status is required")
        RsvpStatus status,

        @Min(value = 1, message = "Party size must be at least 1")
        @Max(value = 20, message = "Party size must not exceed 20")
        Integer partySize,

        @Size(max = 500, message = "Message must not exceed 500 characters")
        String message
) {
}
