package com.eventplanner.budget.dto;

import com.eventplanner.budget.entity.ExpenseCategory;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Validated request payload for adding or updating a budget expense.
 *
 * @param itemName          expense item name (required, max 150 chars)
 * @param category          expense category (required)
 * @param cost              expense cost (> 0.00, 2 decimal places)
 * @param notes             optional notes (max 255 chars)
 * @param confirmOverBudget explicit confirmation flag when expense exceeds total budget
 */
public record ExpenseRequest(
        @NotBlank(message = "Item name is required")
        @Size(max = 150, message = "Item name must not exceed 150 characters")
        String itemName,

        @NotNull(message = "Category is required")
        ExpenseCategory category,

        @NotNull(message = "Cost is required")
        @DecimalMin(value = "0.01", message = "Cost must be greater than zero")
        @Digits(integer = 13, fraction = 2, message = "Cost must have at most 2 decimal places")
        BigDecimal cost,

        @Size(max = 255, message = "Notes must not exceed 255 characters")
        String notes,

        boolean confirmOverBudget
) {
}
