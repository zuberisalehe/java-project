package com.eventplanner.event.mapper;

import com.eventplanner.auth.entity.User;
import com.eventplanner.budget.dto.BudgetSummaryResponse;
import com.eventplanner.event.dto.EventRequest;
import com.eventplanner.event.dto.EventResponse;
import com.eventplanner.event.dto.EventSummaryResponse;
import com.eventplanner.event.entity.Event;
import com.eventplanner.guest.dto.GuestStatsResponse;
import com.eventplanner.shared.entity.BaseEntity;
import com.eventplanner.shared.util.MoneyUtil;
import com.eventplanner.task.dto.TaskProgressResponse;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Mapper converting {@link Event} entities to and from DTOs.
 */
@Component
public class EventMapper {

    /**
     * Creates a new {@link Event} entity from a validated {@link EventRequest}.
     *
     * @param request validated event payload
     * @param owner   authenticated event owner
     * @return unpersisted {@link Event}
     */
    public Event toEntity(EventRequest request, User owner) {
        Event event = new Event();
        event.setOwner(owner);
        applyRequest(event, request);
        event.setCurrency("TZS");
        return event;
    }

    /**
     * Applies updates from an {@link EventRequest} onto an existing {@link Event}.
     *
     * @param event   managed event entity
     * @param request validated update payload
     */
    public void updateEntity(Event event, EventRequest request) {
        applyRequest(event, request);
    }

    /**
     * Maps an {@link Event} entity to a {@link EventResponse}.
     *
     * @param event persisted event entity
     * @return event DTO
     */
    public EventResponse toResponse(Event event) {
        return new EventResponse(
                event.getId(),
                event.getTitle(),
                event.getType(),
                event.getStatus(),
                event.getEventDate(),
                event.getEventTime(),
                event.getLocation(),
                event.getDescription(),
                MoneyUtil.normalize(event.getTotalBudget()),
                event.getCurrency(),
                event.getCreatedAt(),
                event.getUpdatedAt()
        );
    }

    /**
     * Combines an {@link Event} with its live budget, guest, and task summaries.
     *
     * @param event  persisted event entity
     * @param budget budget summary
     * @param guests guest RSVP statistics
     * @param tasks  checklist progress
     * @return aggregated event summary DTO
     */
    public EventSummaryResponse toSummaryResponse(
            Event event,
            BudgetSummaryResponse budget,
            GuestStatsResponse guests,
            TaskProgressResponse tasks) {
        LocalDate today = LocalDate.now(BaseEntity.BUSINESS_ZONE);
        long daysRemaining = ChronoUnit.DAYS.between(today, event.getEventDate());
        return new EventSummaryResponse(
                event.getId(),
                event.getTitle(),
                event.getType(),
                event.getStatus(today),
                event.getEventDate(),
                event.getEventTime(),
                event.getLocation(),
                event.getDescription(),
                MoneyUtil.normalize(event.getTotalBudget()),
                event.getCurrency(),
                daysRemaining,
                budget,
                guests,
                tasks
        );
    }

    private void applyRequest(Event event, EventRequest request) {
        event.setTitle(request.title().trim());
        event.setType(request.type());
        event.setEventDate(request.eventDate());
        event.setEventTime(request.eventTime());
        event.setLocation(trimToNull(request.location()));
        event.setDescription(trimToNull(request.description()));
        event.setTotalBudget(MoneyUtil.normalize(request.totalBudget()));
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
