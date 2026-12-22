package com.eventplanner.task.dto;

/**
 * Task checklist completion progress summary.
 *
 * @param total     total number of tasks for the event
 * @param completed number of completed tasks
 */
public record TaskProgressResponse(
        long total,
        long completed
) {
}
