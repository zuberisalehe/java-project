package com.eventplanner.event.dto;

import com.eventplanner.event.entity.EventType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Validated API payload for creating or updating an event.
 *
 * @param title       event title (required, max 150 chars)
 * @param type        event category (required)
 * @param eventDate   scheduled event date (required, cannot be in the past on creation or date change)
 * @param eventTime   optional event start time
 * @param location    optional venue or city
 * @param description optional event details
 * @param totalBudget planned budget in TZS (non-negative, defaults to 0.00 when omitted)
 */
public record EventRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 150, message = "Title must not exceed 150 characters")
        String title,

        @NotNull(message = "Event type is required")
        EventType type,

        @NotNull(message = "Event date is required")
        LocalDate eventDate,

        LocalTime eventTime,

        @Size(max = 255, message = "Location must not exceed 255 characters")
        String location,

        @Size(max = 5000, message = "Description must not exceed 5000 characters")
        String description,

        @DecimalMin(value = "0.00", message = "Budget cannot be negative")
        @Digits(integer = 13, fraction = 2, message = "Budget must have at most 2 decimal places")
        BigDecimal totalBudget
) {
}
