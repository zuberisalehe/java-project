package com.eventplanner.budget.dto;

import com.eventplanner.budget.entity.ExpenseCategory;

import java.math.BigDecimal;

/**
 * Spend breakdown for a single {@link ExpenseCategory}.
 *
 * @param category expense category
 * @param total    total amount spent in this category
 * @param percent  percentage of total spent (2 dp, {@code HALF_UP})
 */
public record CategoryBreakdownResponse(
        ExpenseCategory category,
        BigDecimal total,
        BigDecimal percent
) {
}
