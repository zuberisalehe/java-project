package com.eventplanner.budget.dto;

import com.eventplanner.budget.entity.ExpenseCategory;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Thymeleaf form-backing object for creating and editing budget expenses.
 */
public class ExpenseForm {

    private Long id;

    @NotBlank(message = "Item name is required")
    @Size(max = 150, message = "Item name must not exceed 150 characters")
    private String itemName;

    @NotNull(message = "Category is required")
    private ExpenseCategory category = ExpenseCategory.VENUE;

    @NotNull(message = "Cost is required")
    @DecimalMin(value = "0.01", message = "Cost must be greater than zero")
    @Digits(integer = 13, fraction = 2, message = "Cost must have at most 2 decimal places")
    private BigDecimal cost;

    @Size(max = 255, message = "Notes must not exceed 255 characters")
    private String notes;

    private boolean confirmOverBudget = false;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public ExpenseCategory getCategory() { return category; }
    public void setCategory(ExpenseCategory category) { this.category = category; }

    public BigDecimal getCost() { return cost; }
    public void setCost(BigDecimal cost) { this.cost = cost; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public boolean isConfirmOverBudget() { return confirmOverBudget; }
    public void setConfirmOverBudget(boolean confirmOverBudget) { this.confirmOverBudget = confirmOverBudget; }

    /**
     * Converts this form into an immutable {@link ExpenseRequest}.
     *
     * @return API-compatible expense request
     */
    public ExpenseRequest toRequest() {
        return new ExpenseRequest(itemName, category, cost, notes, confirmOverBudget);
    }
}
