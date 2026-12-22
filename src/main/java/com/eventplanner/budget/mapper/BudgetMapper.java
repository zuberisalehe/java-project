package com.eventplanner.budget.mapper;

import com.eventplanner.budget.dto.BudgetItemResponse;
import com.eventplanner.budget.dto.BudgetSummaryResponse;
import com.eventplanner.budget.dto.ExpenseRequest;
import com.eventplanner.budget.entity.BudgetItem;
import com.eventplanner.event.entity.Event;
import com.eventplanner.shared.util.MoneyUtil;
import org.springframework.stereotype.Component;

/**
 * Mapper converting {@link BudgetItem} entities to and from DTOs.
 */
@Component
public class BudgetMapper {

    /**
     * Creates a new {@link BudgetItem} entity from a validated {@link ExpenseRequest}.
     *
     * @param request validated expense request
     * @param event   parent event
     * @return unpersisted {@link BudgetItem}
     */
    public BudgetItem toEntity(ExpenseRequest request, Event event) {
        BudgetItem item = new BudgetItem();
        item.setEvent(event);
        applyRequest(item, request);
        return item;
    }

    /**
     * Updates an existing {@link BudgetItem} from a validated {@link ExpenseRequest}.
     *
     * @param item    managed budget item
     * @param request validated expense request
     */
    public void updateEntity(BudgetItem item, ExpenseRequest request) {
        applyRequest(item, request);
    }

    /**
     * Maps a {@link BudgetItem} to a response DTO including an optional updated budget summary.
     *
     * @param item    persisted budget item
     * @param summary optional updated summary
     * @return mapped {@link BudgetItemResponse}
     */
    public BudgetItemResponse toResponse(BudgetItem item, BudgetSummaryResponse summary) {
        return new BudgetItemResponse(
                item.getId(),
                item.getItemName(),
                item.getCategory(),
                MoneyUtil.normalize(item.getCost()),
                item.getNotes(),
                item.getCreatedAt(),
                summary
        );
    }

    private void applyRequest(BudgetItem item, ExpenseRequest request) {
        item.setItemName(request.itemName().trim());
        item.setCategory(request.category());
        item.setCost(MoneyUtil.normalize(request.cost()));
        item.setNotes(request.notes() != null && !request.notes().isBlank()
                ? request.notes().trim()
                : null);
    }
}
