package com.eventplanner.budget.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Aggregated budget overview returned by summary endpoints and alongside expense mutations.
 *
 * @param eventId     event identifier
 * @param currency    currency code ({@code TZS})
 * @param totalBudget configured total budget
 * @param totalSpent  sum of all expense costs
 * @param remaining   {@code totalBudget - totalSpent}
 * @param percentUsed percentage of budget used (2 dp, {@code HALF_UP})
 * @param overBudget  true when {@code totalSpent > totalBudget}
 * @param byCategory  category-level breakdown sorted by spend descending
 */
public record BudgetSummaryResponse(
        Long eventId,
        String currency,
        BigDecimal totalBudget,
        BigDecimal totalSpent,
        BigDecimal remaining,
        BigDecimal percentUsed,
        boolean overBudget,
        List<CategoryBreakdownResponse> byCategory
) {
}
