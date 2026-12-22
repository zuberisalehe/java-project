package com.eventplanner.event.service;

import com.eventplanner.budget.dto.BudgetSummaryResponse;
import com.eventplanner.guest.dto.GuestStatsResponse;
import com.eventplanner.task.dto.TaskProgressResponse;

import java.math.BigDecimal;

/**
 * Clean facade interface decoupling the {@code event} module from future {@code budget},
 * {@code guest}, and {@code task} service implementations during modular construction.
 */
public interface EventMetricsProvider {

    /**
     * Fetches the live budget summary for an owned event.
     *
     * @param eventId     event ID
     * @param totalBudget event's total budget
     * @param currency    currency code
     * @return budget summary
     */
    BudgetSummaryResponse getBudgetSummary(Long eventId, BigDecimal totalBudget, String currency);

    /**
     * Fetches the live guest RSVP statistics for an event.
     *
     * @param eventId event ID
     * @return guest statistics
     */
    GuestStatsResponse getGuestStats(Long eventId);

    /**
     * Fetches the task completion progress for an event.
     *
     * @param eventId event ID
     * @return task progress
     */
    TaskProgressResponse getTaskProgress(Long eventId);
}
