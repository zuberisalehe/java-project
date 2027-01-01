package com.eventplanner.guest.dto;

import java.io.Serializable;

/**
 * Fallback entry returned when sending a reminder to a specific guest fails.
 * Includes the personal RSVP URL so the organizer can always copy and share it manually.
 *
 * @param guestId   guest identifier
 * @param guestName guest display name
 * @param rsvpUrl   personal copyable RSVP link
 * @param whatsappUrl optional prefilled WhatsApp share link when a phone is available
 * @param reason    failure explanation
 */
public record ReminderFailure(
        Long guestId,
        String guestName,
        String rsvpUrl,
        String whatsappUrl,
        String reason
) implements Serializable {
}
