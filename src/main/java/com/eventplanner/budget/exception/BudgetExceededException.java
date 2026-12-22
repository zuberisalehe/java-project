package com.eventplanner.budget.exception;

import java.math.BigDecimal;

/**
 * Thrown when adding or editing an expense would cause {@code totalSpent} to exceed
 * {@code totalBudget} and the client has not confirmed the over-budget action
 * ({@code confirmOverBudget = false}).
 */
public class BudgetExceededException extends RuntimeException {

    private final BigDecimal totalBudget;
    private final BigDecimal totalSpentAfter;
    private final BigDecimal exceedsBy;

    /**
     * Constructs a new {@code BudgetExceededException} with pre-computed overflow values.
     *
     * @param totalBudget    the event's configured total budget
     * @param totalSpentAfter projected total spend if the expense were saved
     */
    public BudgetExceededException(BigDecimal totalBudget, BigDecimal totalSpentAfter) {
        super(buildMessage(totalBudget, totalSpentAfter));
        this.totalBudget = totalBudget;
        this.totalSpentAfter = totalSpentAfter;
        this.exceedsBy = totalSpentAfter.subtract(totalBudget);
    }

    private static String buildMessage(BigDecimal budget, BigDecimal spentAfter) {
        BigDecimal excess = spentAfter.subtract(budget);
        return String.format(
                "This expense exceeds the budget by TZS %,.2f. Confirm to save anyway.",
                excess
        );
    }

    /** @return the event total budget */
    public BigDecimal getTotalBudget() { return totalBudget; }

    /** @return the projected total spent if the expense is accepted */
    public BigDecimal getTotalSpentAfter() { return totalSpentAfter; }

    /** @return the amount by which the budget would be exceeded */
    public BigDecimal getExceedsBy() { return exceedsBy; }
}
