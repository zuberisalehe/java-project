package com.eventplanner.guest.dto;

import com.eventplanner.guest.entity.RsvpStatus;

import java.time.LocalDateTime;

/**
 * Organizer-facing guest DTO exposing RSVP links and status without leaking JPA entities.
 *
 * @param id             guest identifier
 * @param fullName       guest full name
 * @param phone          normalized {@code +255...} phone number or {@code null}
 * @param email          optional email address
 * @param status         current RSVP status
 * @param partySize      party headcount (1-20)
 * @param rsvpToken      unique UUID v4 RSVP token
 * @param rsvpUrl        full shareable personal RSVP URL
 * @param whatsappUrl    prefilled {@code wa.me} click-to-chat URL (null if no phone)
 * @param rsvpMessage    optional message sent by guest
 * @param respondedAt    timestamp of last RSVP submission
 * @param lastReminderAt timestamp of last reminder sent
 */
public record GuestResponse(
        Long id,
        String fullName,
        String phone,
        String email,
        RsvpStatus status,
        int partySize,
        String rsvpToken,
        String rsvpUrl,
        String whatsappUrl,
        String rsvpMessage,
        LocalDateTime respondedAt,
        LocalDateTime lastReminderAt
) {
}
