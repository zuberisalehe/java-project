package com.eventplanner.event.dto;

import com.eventplanner.budget.dto.BudgetSummaryResponse;
import com.eventplanner.event.entity.EventStatus;
import com.eventplanner.event.entity.EventType;
import com.eventplanner.guest.dto.GuestStatsResponse;
import com.eventplanner.task.dto.TaskProgressResponse;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Rich event summary DTO combining event attributes with live budget, guest RSVP, and task progress.
 *
 * @param id             event identifier
 * @param title          event title
 * @param type           event type
 * @param status         derived event status
 * @param eventDate      scheduled date
 * @param eventTime      optional time
 * @param location       optional venue
 * @param description    optional description
 * @param totalBudget    configured total budget
 * @param currency       currency code
 * @param daysRemaining  days until the event (0 if today, negative if completed)
 * @param budget         live budget summary
 * @param guests         live guest RSVP counts
 * @param tasks          live checklist progress
 */
public record EventSummaryResponse(
        Long id,
        String title,
        EventType type,
        EventStatus status,
        LocalDate eventDate,
        LocalTime eventTime,
        String location,
        String description,
        BigDecimal totalBudget,
        String currency,
        long daysRemaining,
        BudgetSummaryResponse budget,
        GuestStatsResponse guests,
        TaskProgressResponse tasks
) {
}
