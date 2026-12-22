package com.eventplanner.budget.controller;

import com.eventplanner.auth.service.CurrentUserService;
import com.eventplanner.budget.dto.BudgetItemResponse;
import com.eventplanner.budget.dto.BudgetSummaryResponse;
import com.eventplanner.budget.dto.ExpenseRequest;
import com.eventplanner.budget.service.BudgetService;
import com.eventplanner.report.service.EventReportService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

/**
 * Stateless REST controller for event expense management and budget summary calculations.
 */
@RestController
@RequestMapping("/api")
public class BudgetApiController {

    private final BudgetService budgetService;
    private final EventReportService eventReportService;
    private final CurrentUserService currentUserService;

    public BudgetApiController(
            BudgetService budgetService,
            EventReportService eventReportService,
            CurrentUserService currentUserService) {
        this.budgetService = budgetService;
        this.eventReportService = eventReportService;
        this.currentUserService = currentUserService;
    }

    /**
     * Lists all expense items for an owned event.
     */
    @GetMapping("/events/{id}/budget")
    public List<BudgetItemResponse> listExpenses(
            Authentication authentication,
            @PathVariable Long id) {

        Long userId = currentUserService.requireUserId(authentication);
        return budgetService.listExpenses(id, userId);
    }

    /**
     * Adds an expense to an owned event, returning 409 BUDGET_EXCEEDED if unconfirmed overflow occurs.
     */
    @PostMapping("/events/{id}/budget")
    public ResponseEntity<BudgetItemResponse> addExpense(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody ExpenseRequest request) {

        Long userId = currentUserService.requireUserId(authentication);
        BudgetItemResponse created = budgetService.addExpense(id, userId, request);
        return ResponseEntity
                .created(URI.create("/api/budget/" + created.id()))
                .body(created);
    }

    /**
     * Returns real-time budget summary and per-category breakdown for an owned event.
     */
    @GetMapping("/events/{id}/budget/summary")
    public BudgetSummaryResponse getSummary(
            Authentication authentication,
            @PathVariable Long id) {

        Long userId = currentUserService.requireUserId(authentication);
        return budgetService.getSummary(id, userId);
    }

    @GetMapping("/events/{id}/budget/report.pdf")
    public ResponseEntity<byte[]> downloadBudgetReport(
            Authentication authentication,
            @PathVariable Long id) {
        Long userId = currentUserService.requireUserId(authentication);
        byte[] report = eventReportService.budgetPdf(id, userId);
        return ResponseEntity.ok()
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"event-" + id + "-budget.pdf\"")
                .contentType(org.springframework.http.MediaType.APPLICATION_PDF)
                .body(report);
    }

    /**
     * Updates an existing owned expense item.
     */
    @PutMapping("/budget/{itemId}")
    public BudgetItemResponse updateExpense(
            Authentication authentication,
            @PathVariable Long itemId,
            @Valid @RequestBody ExpenseRequest request) {

        Long userId = currentUserService.requireUserId(authentication);
        return budgetService.updateExpense(itemId, userId, request);
    }

    /**
     * Deletes an owned expense item.
     */
    @DeleteMapping("/budget/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteExpense(
            Authentication authentication,
            @PathVariable Long itemId) {

        Long userId = currentUserService.requireUserId(authentication);
        budgetService.deleteExpense(itemId, userId);
    }
}
