package com.eventplanner.guest.dto;

import java.io.Serializable;
import java.util.List;

/**
 * Aggregated delivery outcome after sending invitations or reminders to guests.
 *
 * @param sent     number of reminders sent successfully
 * @param failed   number of reminders that failed
 * @param failures per-guest failure details with copyable RSVP fallback links
 */
public record RemindGuestsResponse(
        int sent,
        int failed,
        List<ReminderFailure> failures
) implements Serializable {
}
