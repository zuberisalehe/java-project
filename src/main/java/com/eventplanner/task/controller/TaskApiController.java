package com.eventplanner.task.controller;

import com.eventplanner.auth.service.CurrentUserService;
import com.eventplanner.task.dto.TaskRequest;
import com.eventplanner.task.dto.TaskResponse;
import com.eventplanner.task.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST API for event checklist tasks.
 */
@RestController
public class TaskApiController {

    private final TaskService taskService;
    private final CurrentUserService currentUserService;

    public TaskApiController(TaskService taskService, CurrentUserService currentUserService) {
        this.taskService = taskService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/api/events/{eventId}/tasks")
    public List<TaskResponse> listTasks(Authentication authentication, @PathVariable Long eventId) {
        return taskService.listTasks(eventId, currentUserService.requireUserId(authentication));
    }

    @PostMapping("/api/events/{eventId}/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    public TaskResponse createTask(
            Authentication authentication,
            @PathVariable Long eventId,
            @Valid @RequestBody TaskRequest request) {
        return taskService.createTask(eventId, currentUserService.requireUserId(authentication), request);
    }

    @PutMapping("/api/tasks/{taskId}")
    public TaskResponse updateTask(
            Authentication authentication,
            @PathVariable Long taskId,
            @Valid @RequestBody TaskRequest request) {
        return taskService.updateTask(taskId, currentUserService.requireUserId(authentication), request);
    }

    @DeleteMapping("/api/tasks/{taskId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTask(Authentication authentication, @PathVariable Long taskId) {
        taskService.deleteTask(taskId, currentUserService.requireUserId(authentication));
    }
}
