package com.eventplanner.admin.dto;

/**
 * Aggregate platform counters visible to administrators.
 */
public record AdminStatsResponse(
        long users,
        long events,
        long guests,
        long rsvps,
        long notificationsSent,
        long notificationsFailed
) {
}
