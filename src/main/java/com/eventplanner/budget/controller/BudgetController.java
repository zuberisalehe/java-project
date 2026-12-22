package com.eventplanner.budget.controller;

import com.eventplanner.auth.service.CurrentUserService;
import com.eventplanner.budget.dto.ExpenseForm;
import com.eventplanner.budget.exception.BudgetExceededException;
import com.eventplanner.budget.service.BudgetService;
import com.eventplanner.shared.exception.BusinessValidationException;
import com.eventplanner.shared.util.MoneyUtil;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Thymeleaf web controller for adding, updating, and deleting event expenses,
 * including the over-budget confirmation prompt flow.
 */
@Controller
@RequestMapping("/events/{eventId}/budget")
public class BudgetController {

    private final BudgetService budgetService;
    private final CurrentUserService currentUserService;

    public BudgetController(BudgetService budgetService, CurrentUserService currentUserService) {
        this.budgetService = budgetService;
        this.currentUserService = currentUserService;
    }

    /**
     * Adds an expense from the Budget tab form, prompting for confirmation if over budget.
     */
    @PostMapping
    public String addExpense(
            Authentication authentication,
            @PathVariable Long eventId,
            @Valid @ModelAttribute("expenseForm") ExpenseForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Please provide a valid item name, category, and cost (> 0).");
            return "redirect:/events/" + eventId + "?tab=budget";
        }

        Long userId = currentUserService.requireUserId(authentication);
        try {
            budgetService.addExpense(eventId, userId, form.toRequest());
            redirectAttributes.addFlashAttribute("successMessage", "Expense added.");
        } catch (BudgetExceededException ex) {
            attachOverBudgetPrompt(redirectAttributes, form, null, ex);
        } catch (BusinessValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/events/" + eventId + "?tab=budget";
    }

    /**
     * Updates an existing expense item from the Budget tab edit modal.
     */
    @PostMapping("/{itemId}/edit")
    public String updateExpense(
            Authentication authentication,
            @PathVariable Long eventId,
            @PathVariable Long itemId,
            @Valid @ModelAttribute("expenseForm") ExpenseForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Please provide a valid item name, category, and cost (> 0).");
            return "redirect:/events/" + eventId + "?tab=budget";
        }

        Long userId = currentUserService.requireUserId(authentication);
        try {
            budgetService.updateExpense(itemId, userId, form.toRequest());
            redirectAttributes.addFlashAttribute("successMessage", "Expense updated.");
        } catch (BudgetExceededException ex) {
            attachOverBudgetPrompt(redirectAttributes, form, itemId, ex);
        } catch (BusinessValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/events/" + eventId + "?tab=budget";
    }

    /**
     * Deletes an expense item from the Budget tab.
     */
    @PostMapping("/{itemId}/delete")
    public String deleteExpense(
            Authentication authentication,
            @PathVariable Long eventId,
            @PathVariable Long itemId,
            RedirectAttributes redirectAttributes) {

        Long userId = currentUserService.requireUserId(authentication);
        budgetService.deleteExpense(itemId, userId);
        redirectAttributes.addFlashAttribute("successMessage", "Expense deleted.");
        return "redirect:/events/" + eventId + "?tab=budget";
    }

    private void attachOverBudgetPrompt(
            RedirectAttributes redirectAttributes,
            ExpenseForm form,
            Long editItemId,
            BudgetExceededException ex) {
        redirectAttributes.addFlashAttribute("overBudgetPrompt", true);
        redirectAttributes.addFlashAttribute("overBudgetExcessFormatted", MoneyUtil.formatTzs(ex.getExceedsBy()));
        redirectAttributes.addFlashAttribute("pendingExpense", form);
        redirectAttributes.addFlashAttribute("pendingEditItemId", editItemId);
    }
}
