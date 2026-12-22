package com.eventplanner.event.dto;

/**
 * Aggregated metrics displayed on the organizer's dashboard header.
 *
 * @param totalEvents             total events owned by the user
 * @param upcomingEvents          events scheduled today or in the future
 * @param pendingGuests           total PENDING guests across all owned events
 * @param nextEventId             ID of the nearest upcoming event (or {@code null})
 * @param nextEventTitle          title of the nearest upcoming event (or {@code null})
 * @param nextEventDaysRemaining  days remaining until the nearest upcoming event (or {@code null})
 */
public record DashboardStatsResponse(
        long totalEvents,
        long upcomingEvents,
        long pendingGuests,
        Long nextEventId,
        String nextEventTitle,
        Long nextEventDaysRemaining
) {
}
