package com.eventplanner.task.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Validated task create/update payload.
 */
public record TaskRequest(
        @NotBlank @Size(max = 200) String title,
        LocalDate dueDate,
        boolean completed
) {
}
