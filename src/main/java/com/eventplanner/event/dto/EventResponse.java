package com.eventplanner.event.dto;

import com.eventplanner.event.entity.EventStatus;
import com.eventplanner.event.entity.EventType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Core event representation returned by event creation and update endpoints.
 *
 * @param id          event identifier
 * @param title       event title
 * @param type        event category
 * @param status      derived lifecycle status
 * @param eventDate   scheduled date
 * @param eventTime   optional start time
 * @param location    optional venue
 * @param description optional notes
 * @param totalBudget total configured budget
 * @param currency    3-letter ISO currency code ({@code TZS})
 * @param createdAt   creation timestamp
 * @param updatedAt   last update timestamp
 */
public record EventResponse(
        Long id,
        String title,
        EventType type,
        EventStatus status,
        LocalDate eventDate,
        LocalTime eventTime,
        String location,
        String description,
        BigDecimal totalBudget,
        String currency,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
