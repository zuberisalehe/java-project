package com.eventplanner.budget.dto;

import com.eventplanner.budget.entity.ExpenseCategory;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Response DTO representing a budget expense item together with the updated event budget summary.
 *
 * @param id        expense identifier
 * @param itemName  expense item name
 * @param category  expense category
 * @param cost      expense cost
 * @param notes     optional notes
 * @param createdAt creation timestamp
 * @param summary   updated budget summary (null when listed in bulk)
 */
public record BudgetItemResponse(
        Long id,
        String itemName,
        ExpenseCategory category,
        BigDecimal cost,
        String notes,
        LocalDateTime createdAt,
        BudgetSummaryResponse summary
) {
}
