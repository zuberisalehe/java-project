package com.eventplanner.guest.dto;

import com.eventplanner.notification.entity.Channel;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * Request payload for sending RSVP invitations or reminders to guests.
 *
 * @param channel  delivery channel ({@code SMS}, {@code EMAIL}, or {@code WHATSAPP})
 * @param guestIds optional target guest IDs; when null/empty, targets all {@code PENDING} and {@code MAYBE} guests
 */
public record RemindGuestsRequest(
        @NotNull(message = "Notification channel is required")
        Channel channel,

        List<Long> guestIds
) {
}
