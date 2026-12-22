package com.eventplanner.budget.service;

import com.eventplanner.budget.dto.BudgetItemResponse;
import com.eventplanner.budget.dto.BudgetSummaryResponse;
import com.eventplanner.budget.dto.ExpenseRequest;

import java.util.List;

/**
 * Business-logic service for managing event expenses and real-time {@link java.math.BigDecimal} budget math.
 */
public interface BudgetService {

    /**
     * Lists all expenses for an owned event.
     *
     * @param eventId event ID
     * @param userId  owner user ID
     * @return ordered list of expense responses
     */
    List<BudgetItemResponse> listExpenses(Long eventId, Long userId);

    /**
     * Computes real-time budget summary and per-category breakdown for an owned event.
     *
     * @param eventId event ID
     * @param userId  owner user ID
     * @return budget summary response
     */
    BudgetSummaryResponse getSummary(Long eventId, Long userId);

    /**
     * Adds an expense to an owned event, enforcing the over-budget confirmation rule (BUD-04).
     *
     * @param eventId event ID
     * @param userId  owner user ID
     * @param request validated expense payload
     * @return saved expense with updated budget summary
     */
    BudgetItemResponse addExpense(Long eventId, Long userId, ExpenseRequest request);

    /**
     * Updates an existing expense item owned by the user, enforcing over-budget confirmation.
     *
     * @param itemId  expense item ID
     * @param userId  owner user ID
     * @param request validated expense payload
     * @return updated expense with updated budget summary
     */
    BudgetItemResponse updateExpense(Long itemId, Long userId, ExpenseRequest request);

    /**
     * Deletes an expense item owned by the user.
     *
     * @param itemId expense item ID
     * @param userId owner user ID
     */
    void deleteExpense(Long itemId, Long userId);
}
