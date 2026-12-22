package com.eventplanner.guest.dto;

import com.eventplanner.event.entity.EventType;
import com.eventplanner.guest.entity.RsvpStatus;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Safe public RSVP view DTO revealing only the invited guest's name, status,
 * and basic event details (never organizer PII or other guests).
 *
 * @param guestName   invited guest's full name
 * @param status      current RSVP status
 * @param partySize   current party size
 * @param rsvpMessage existing message from guest
 * @param completed   true if event date has passed and RSVP editing is closed
 * @param event       public event details
 */
public record PublicRsvpDetailsResponse(
        String guestName,
        RsvpStatus status,
        int partySize,
        String rsvpMessage,
        boolean completed,
        PublicEventInfo event
) {
    /**
     * Publicly visible event details shown on the RSVP invitation card.
     *
     * @param title       event title
     * @param type        event category
     * @param date        event date
     * @param time        optional start time
     * @param location    optional venue
     * @param description optional event description
     */
    public record PublicEventInfo(
            String title,
            EventType type,
            LocalDate date,
            LocalTime time,
            String location,
            String description
    ) {
    }
}
