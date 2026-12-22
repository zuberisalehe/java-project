package com.eventplanner.task.service;

import com.eventplanner.task.dto.TaskRequest;
import com.eventplanner.task.dto.TaskResponse;

import java.util.List;

/**
 * Owner-scoped checklist operations.
 */
public interface TaskService {

    /**
     * Lists checklist tasks for an event owned by the supplied user.
     */
    List<TaskResponse> listTasks(Long eventId, Long ownerId);

    /**
     * Adds a task to an event owned by the supplied user.
     */
    TaskResponse createTask(Long eventId, Long ownerId, TaskRequest request);

    /**
     * Updates a task only when its parent event belongs to the supplied user.
     */
    TaskResponse updateTask(Long taskId, Long ownerId, TaskRequest request);

    /**
     * Deletes a task only when its parent event belongs to the supplied user.
     */
    void deleteTask(Long taskId, Long ownerId);
}
