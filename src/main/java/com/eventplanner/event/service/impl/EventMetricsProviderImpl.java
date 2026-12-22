package com.eventplanner.event.service.impl;

import com.eventplanner.budget.dto.BudgetSummaryResponse;
import com.eventplanner.budget.dto.CategoryBreakdownResponse;
import com.eventplanner.budget.repository.BudgetItemRepository;
import com.eventplanner.event.service.EventMetricsProvider;
import com.eventplanner.guest.dto.GuestStatsResponse;
import com.eventplanner.guest.entity.RsvpStatus;
import com.eventplanner.guest.repository.GuestRepository;
import com.eventplanner.shared.util.MoneyUtil;
import com.eventplanner.task.dto.TaskProgressResponse;
import com.eventplanner.task.repository.TaskRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * SQL-aggregated implementation of {@link EventMetricsProvider} reading budget, guest,
 * and task metrics cleanly without N+1 queries.
 */
@Component
@Transactional(readOnly = true)
public class EventMetricsProviderImpl implements EventMetricsProvider {

    private final BudgetItemRepository budgetItemRepository;
    private final GuestRepository guestRepository;
    private final TaskRepository taskRepository;

    public EventMetricsProviderImpl(
            BudgetItemRepository budgetItemRepository,
            GuestRepository guestRepository,
            TaskRepository taskRepository) {
        this.budgetItemRepository = budgetItemRepository;
        this.guestRepository = guestRepository;
        this.taskRepository = taskRepository;
    }

    @Override
    public BudgetSummaryResponse getBudgetSummary(Long eventId, BigDecimal totalBudget, String currency) {
        BigDecimal totalSpent = MoneyUtil.normalize(budgetItemRepository.sumCostByEventId(eventId));
        MoneyUtil.BudgetCalculation calc = MoneyUtil.summarize(totalBudget, totalSpent);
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
                currency,
                calc.totalBudget(),
                calc.totalSpent(),
                calc.remaining(),
                calc.percentUsed(),
                calc.overBudget(),
                byCategory
        );
    }

    @Override
    public GuestStatsResponse getGuestStats(Long eventId) {
        List<GuestRepository.StatusCount> rows = guestRepository.countByStatus(eventId);
        Map<RsvpStatus, Long> counts = new EnumMap<>(RsvpStatus.class);
        long attendingHeads = 0L;

        for (GuestRepository.StatusCount row : rows) {
            counts.put(row.getStatus(), row.getGuests());
            if (row.getStatus() == RsvpStatus.ATTENDING) {
                attendingHeads = row.getHeads();
            }
        }

        long pending = counts.getOrDefault(RsvpStatus.PENDING, 0L);
        long attending = counts.getOrDefault(RsvpStatus.ATTENDING, 0L);
        long declined = counts.getOrDefault(RsvpStatus.DECLINED, 0L);
        long maybe = counts.getOrDefault(RsvpStatus.MAYBE, 0L);
        long invited = pending + attending + declined + maybe;
        long responded = invited - pending;

        BigDecimal responseRate = invited == 0
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.valueOf(responded)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(invited), 2, RoundingMode.HALF_UP);

        return new GuestStatsResponse(
                invited, pending, attending, declined, maybe, attendingHeads, responseRate
        );
    }

    @Override
    public TaskProgressResponse getTaskProgress(Long eventId) {
        long total = taskRepository.countByEventId(eventId);
        long completed = taskRepository.countByEventIdAndCompletedTrue(eventId);
        return new TaskProgressResponse(total, completed);
    }
}
