package com.eventplanner.task.dto;

import java.time.LocalDate;

/**
 * Safe task representation returned by the API and rendered in the event checklist.
 */
public record TaskResponse(
        Long id,
        String title,
        LocalDate dueDate,
        boolean completed
) {
}
