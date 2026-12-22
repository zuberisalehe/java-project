package com.eventplanner.guest.dto;

import com.eventplanner.guest.entity.RsvpStatus;

/**
 * Confirmation payload returned after a guest submits an RSVP response.
 *
 * @param status  recorded RSVP status
 * @param message friendly confirmation text
 */
public record PublicRsvpSubmitResponse(
        RsvpStatus status,
        String message
) {
}
