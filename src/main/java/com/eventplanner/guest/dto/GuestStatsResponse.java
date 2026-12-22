package com.eventplanner.guest.dto;

import java.math.BigDecimal;

/**
 * Guest RSVP statistics dashboard summary for an event.
 *
 * @param invited             total invited guests
 * @param pending             guests with status {@code PENDING}
 * @param attending           guests with status {@code ATTENDING}
 * @param declined            guests with status {@code DECLINED}
 * @param maybe               guests with status {@code MAYBE}
 * @param attendingHeadCount  sum of {@code partySize} for {@code ATTENDING} guests
 * @param responseRatePercent percentage of non-pending responses (2 dp, {@code HALF_UP})
 */
public record GuestStatsResponse(
        long invited,
        long pending,
        long attending,
        long declined,
        long maybe,
        long attendingHeadCount,
        BigDecimal responseRatePercent
) {
}
