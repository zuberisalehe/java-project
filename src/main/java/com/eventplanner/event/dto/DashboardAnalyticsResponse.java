package com.eventplanner.event.dto;

import com.eventplanner.budget.entity.ExpenseCategory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Aggregated analytics payload powering the organizer dashboard charts,
 * weekly calendar strip, and RSVP/task progress bars.
 *
 * @param totalBudgetAllEvents  sum of total budgets across all owned events
 * @param totalSpentAllEvents   sum of expenses across all owned events
 * @param formattedTotalSpent   compact TZS total spent label for the donut chart center
 * @param currentMonthLabel     formatted month and year (e.g. {@code December 2026})
 * @param calendarDays          7 days (Mon–Sun) of the current week with event markers
 * @param trendLabels           event titles for the spending area chart
 * @param trendSpentValues      spent amounts matching {@code trendLabels}
 * @param trendBudgetValues     budget amounts matching {@code trendLabels}
 * @param topCategories         aggregated spend breakdown by category
 * @param totalInvitedGuests    total invited guests across all owned events
 * @param attendingPercent      percentage of guests attending
 * @param maybePercent          percentage of guests marked maybe
 * @param pendingPercent        percentage of guests pending
 * @param declinedPercent       percentage of guests declined
 * @param taskCompletionPercent percentage of completed tasks across all owned events
 */
public record DashboardAnalyticsResponse(
        BigDecimal totalBudgetAllEvents,
        BigDecimal totalSpentAllEvents,
        String formattedTotalSpent,
        String currentMonthLabel,
        List<CalendarDayItem> calendarDays,
        List<String> trendLabels,
        List<BigDecimal> trendSpentValues,
        List<BigDecimal> trendBudgetValues,
        List<CategoryShareItem> topCategories,
        long totalInvitedGuests,
        int attendingPercent,
        int maybePercent,
        int pendingPercent,
        int declinedPercent,
        int taskCompletionPercent
) {
    /**
     * Single day cell in the weekly calendar strip.
     *
     * @param date       calendar date
     * @param dayOfWeek  short weekday label ({@code Mon}, {@code Tue}, ...)
     * @param dayOfMonth day number ({@code 1..31})
     * @param today      true when this cell matches today in {@code Africa/Dar_es_Salaam}
     * @param hasEvent   true when at least one owned event is scheduled on this date
     */
    public record CalendarDayItem(
            LocalDate date,
            String dayOfWeek,
            int dayOfMonth,
            boolean today,
            boolean hasEvent
    ) {
    }

    /**
     * Aggregated category spend entry for the dashboard donut chart.
     *
     * @param category expense category
     * @param total    total amount spent in TZS
     * @param percent  share of total spent (0–100)
     */
    public record CategoryShareItem(
            ExpenseCategory category,
            BigDecimal total,
            BigDecimal percent
    ) {
    }
}
