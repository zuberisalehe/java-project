package com.eventplanner.event.dto;

/**
 * Result of adding an event to Google Calendar or generating an {@code .ics} fallback link.
 *
 * @param calendarEventId external Google Calendar event ID (or {@code null} for ICS fallback)
 * @param htmlLink        direct link to Google Calendar event or {@code .ics} download URL
 * @param fallback        true when Google Calendar API is unavailable and {@code .ics} fallback applies
 */
public record CalendarLinkResponse(
        String calendarEventId,
        String htmlLink,
        boolean fallback
) {
}
