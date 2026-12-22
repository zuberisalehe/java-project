package com.eventplanner.event.service;

import com.eventplanner.event.dto.CalendarLinkResponse;
import com.eventplanner.event.entity.Event;

/**
 * Calendar integration service supporting Google Calendar API sync and server-side {@code .ics} generation.
 */
public interface CalendarService {

    /**
     * Generates a standards-compliant iCalendar ({@code .ics}) payload for an owned event.
     *
     * @param eventId event ID
     * @param userId  owner user ID
     * @return UTF-8 bytes of the {@code .ics} file
     */
    byte[] generateIcs(Long eventId, Long userId);

    /**
     * Generates an iCalendar ({@code .ics}) attachment from an already-loaded {@link Event}.
     *
     * @param event loaded event entity
     * @return UTF-8 bytes of the {@code .ics} file
     */
    byte[] generateIcsForEvent(Event event);

    /**
     * Attempts to push the event to Google Calendar using an optional OAuth2 access token,
     * falling back gracefully to an {@code .ics} download link when unavailable.
     *
     * @param eventId     event ID
     * @param userId      owner user ID
     * @param accessToken optional Google OAuth2 bearer token
     * @return calendar link or {@code .ics} fallback response
     */
    CalendarLinkResponse addToGoogleCalendar(Long eventId, Long userId, String accessToken);
}
