package com.eventplanner.event.service;

import com.eventplanner.event.dto.DashboardAnalyticsResponse;
import com.eventplanner.event.dto.DashboardStatsResponse;
import com.eventplanner.event.dto.EventRequest;
import com.eventplanner.event.dto.EventResponse;
import com.eventplanner.event.dto.EventSummaryResponse;
import com.eventplanner.event.entity.EventStatus;
import com.eventplanner.event.entity.EventType;
import com.eventplanner.shared.dto.PageResponse;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;

/**
 * Business-logic service for managing organizer events, search/filtering, and dashboard metrics.
 */
public interface EventService {

    /**
     * Creates a new event owned by the given user, enforcing non-past dates and non-negative budget.
     *
     * @param userId  owner user ID
     * @param request validated event creation payload
     * @return created event response
     */
    EventResponse createEvent(Long userId, EventRequest request);

    /**
     * Updates an owned event. Validates that the date is not in the past when changed.
     *
     * @param eventId event ID
     * @param userId  owner user ID
     * @param request validated update payload
     * @return updated event response
     */
    EventResponse updateEvent(Long eventId, Long userId, EventRequest request);

    /**
     * Deletes an owned event and cascades to its budget items, guests, and tasks.
     *
     * @param eventId event ID
     * @param userId  owner user ID
     */
    void deleteEvent(Long eventId, Long userId);

    /**
     * Loads a single owned event together with live budget, guest, and task summaries.
     *
     * @param eventId event ID
     * @param userId  owner user ID
     * @return rich event summary DTO
     */
    EventSummaryResponse getEvent(Long eventId, Long userId);

    /**
     * Searches and filters events owned by the user, sorted by date ascending.
     *
     * @param userId   owner user ID
     * @param keyword  optional title/location search term
     * @param type     optional event type filter
     * @param status   optional derived status filter
     * @param from     optional inclusive start date
     * @param to       optional inclusive end date
     * @param pageable pagination parameters
     * @return paginated event summaries
     */
    PageResponse<EventSummaryResponse> searchEvents(
            Long userId,
            String keyword,
            EventType type,
            EventStatus status,
            LocalDate from,
            LocalDate to,
            Pageable pageable
    );

    /**
     * Computes high-level organizer dashboard metrics (totals, pending guests, next event countdown).
     *
     * @param userId owner user ID
     * @return dashboard statistics DTO
     */
    DashboardStatsResponse getDashboardStats(Long userId);

    /**
     * Computes aggregated chart series, category totals, RSVP percentages, and weekly calendar data
     * for the organizer dashboard.
     *
     * @param userId owner user ID
     * @return dashboard analytics DTO
     */
    DashboardAnalyticsResponse getDashboardAnalytics(Long userId);
}
