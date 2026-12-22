package com.eventplanner.budget.service.impl;

import com.eventplanner.budget.dto.BudgetItemResponse;
import com.eventplanner.budget.dto.BudgetSummaryResponse;
import com.eventplanner.budget.dto.CategoryBreakdownResponse;
import com.eventplanner.budget.dto.ExpenseRequest;
import com.eventplanner.budget.entity.BudgetItem;
import com.eventplanner.budget.exception.BudgetExceededException;
import com.eventplanner.budget.mapper.BudgetMapper;
import com.eventplanner.budget.repository.BudgetItemRepository;
import com.eventplanner.budget.service.BudgetService;
import com.eventplanner.event.entity.Event;
import com.eventplanner.event.repository.EventRepository;
import com.eventplanner.shared.exception.BusinessValidationException;
import com.eventplanner.shared.exception.ResourceNotFoundException;
import com.eventplanner.shared.util.MoneyUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Concrete implementation of {@link BudgetService} enforcing ownership isolation,
 * {@link BigDecimal} budget arithmetic, and over-budget confirmation warnings.
 */
@Service
@Transactional
public class BudgetServiceImpl implements BudgetService {

    private static final Logger log = LoggerFactory.getLogger(BudgetServiceImpl.class);

    private final EventRepository eventRepository;
    private final BudgetItemRepository budgetItemRepository;
    private final BudgetMapper budgetMapper;

    public BudgetServiceImpl(
            EventRepository eventRepository,
            BudgetItemRepository budgetItemRepository,
            BudgetMapper budgetMapper) {
        this.eventRepository = eventRepository;
        this.budgetItemRepository = budgetItemRepository;
        this.budgetMapper = budgetMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BudgetItemResponse> listExpenses(Long eventId, Long userId) {
        eventRepository.findByIdAndOwnerId(eventId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        return budgetItemRepository.findByEventIdOrderByCreatedAtDescIdDesc(eventId)
                .stream()
                .map(item -> budgetMapper.toResponse(item, null))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public BudgetSummaryResponse getSummary(Long eventId, Long userId) {
        Event event = eventRepository.findByIdAndOwnerId(eventId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        return buildSummary(event);
    }

    @Override
    public BudgetItemResponse addExpense(Long eventId, Long userId, ExpenseRequest request) {
        Event event = eventRepository.findByIdAndOwnerId(eventId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));

        BigDecimal normalizedCost = validatePositiveCost(request.cost());
        BigDecimal currentSpent = MoneyUtil.normalize(budgetItemRepository.sumCostByEventId(eventId));
        BigDecimal spentAfter = currentSpent.add(normalizedCost);
        BigDecimal totalBudget = MoneyUtil.normalize(event.getTotalBudget());

        if (spentAfter.compareTo(totalBudget) > 0 && !request.confirmOverBudget()) {
            throw new BudgetExceededException(totalBudget, spentAfter);
        }

        BudgetItem item = budgetMapper.toEntity(request, event);
        BudgetItem saved = budgetItemRepository.save(item);
        log.info("Expense added: id={} eventId={} cost={}", saved.getId(), eventId, normalizedCost);
        return budgetMapper.toResponse(saved, buildSummary(event));
    }

    @Override
    public BudgetItemResponse updateExpense(Long itemId, Long userId, ExpenseRequest request) {
        BudgetItem item = budgetItemRepository.findByIdAndEventOwnerId(itemId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Expense not found"));

        Event event = item.getEvent();
        BigDecimal normalizedCost = validatePositiveCost(request.cost());
        BigDecimal currentSpent = MoneyUtil.normalize(budgetItemRepository.sumCostByEventId(event.getId()));
        BigDecimal spentAfter = currentSpent.subtract(MoneyUtil.normalize(item.getCost())).add(normalizedCost);
        BigDecimal totalBudget = MoneyUtil.normalize(event.getTotalBudget());

        if (spentAfter.compareTo(totalBudget) > 0 && !request.confirmOverBudget()) {
            throw new BudgetExceededException(totalBudget, spentAfter);
        }

        budgetMapper.updateEntity(item, request);
        BudgetItem saved = budgetItemRepository.save(item);
        log.info("Expense updated: id={} eventId={} cost={}", saved.getId(), event.getId(), normalizedCost);
        return budgetMapper.toResponse(saved, buildSummary(event));
    }

    @Override
    public void deleteExpense(Long itemId, Long userId) {
        BudgetItem item = budgetItemRepository.findByIdAndEventOwnerId(itemId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Expense not found"));
        budgetItemRepository.delete(item);
        log.info("Expense deleted: id={} eventId={}", itemId, item.getEvent().getId());
    }

    private BudgetSummaryResponse buildSummary(Event event) {
        Long eventId = event.getId();
        BigDecimal totalSpent = MoneyUtil.normalize(budgetItemRepository.sumCostByEventId(eventId));
        MoneyUtil.BudgetCalculation calc = MoneyUtil.summarize(event.getTotalBudget(), totalSpent);

        List<CategoryBreakdownResponse> byCategory = budgetItemRepository.totalsByCategory(eventId)
                .stream()
                .map(row -> new CategoryBreakdownResponse(
                        row.getCategory(),
                        MoneyUtil.normalize(row.getTotal()),
                        MoneyUtil.categoryPercent(row.getTotal(), totalSpent)
                ))
                .toList();

        return new BudgetSummaryResponse(
                eventId,
                event.getCurrency(),
                calc.totalBudget(),
                calc.totalSpent(),
                calc.remaining(),
                calc.percentUsed(),
                calc.overBudget(),
                byCategory
        );
    }

    private BigDecimal validatePositiveCost(BigDecimal cost) {
        if (cost == null || cost.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessValidationException("cost", "Cost must be greater than zero");
        }
        return MoneyUtil.normalize(cost);
    }
}
