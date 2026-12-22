package com.eventplanner.task.service.impl;

import com.eventplanner.event.entity.Event;
import com.eventplanner.event.repository.EventRepository;
import com.eventplanner.shared.exception.ResourceNotFoundException;
import com.eventplanner.task.dto.TaskRequest;
import com.eventplanner.task.dto.TaskResponse;
import com.eventplanner.task.entity.Task;
import com.eventplanner.task.repository.TaskRepository;
import com.eventplanner.task.service.TaskService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Implements checklist operations while enforcing ownership through each parent event.
 */
@Service
@Transactional
public class TaskServiceImpl implements TaskService {

    private final EventRepository eventRepository;
    private final TaskRepository taskRepository;

    public TaskServiceImpl(EventRepository eventRepository, TaskRepository taskRepository) {
        this.eventRepository = eventRepository;
        this.taskRepository = taskRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaskResponse> listTasks(Long eventId, Long ownerId) {
        requireOwnedEvent(eventId, ownerId);
        return taskRepository.findByEventIdOrderByCompletedAscDueDateAscCreatedAtAsc(eventId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public TaskResponse createTask(Long eventId, Long ownerId, TaskRequest request) {
        Event event = requireOwnedEvent(eventId, ownerId);
        Task task = new Task();
        task.setEvent(event);
        apply(task, request);
        return toResponse(taskRepository.save(task));
    }

    @Override
    public TaskResponse updateTask(Long taskId, Long ownerId, TaskRequest request) {
        Task task = taskRepository.findByIdAndEventOwnerId(taskId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found"));
        apply(task, request);
        return toResponse(taskRepository.save(task));
    }

    @Override
    public void deleteTask(Long taskId, Long ownerId) {
        Task task = taskRepository.findByIdAndEventOwnerId(taskId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found"));
        taskRepository.delete(task);
    }

    private Event requireOwnedEvent(Long eventId, Long ownerId) {
        return eventRepository.findByIdAndOwnerId(eventId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
    }

    private void apply(Task task, TaskRequest request) {
        task.setTitle(request.title().trim());
        task.setDueDate(request.dueDate());
        task.setCompleted(request.completed());
    }

    private TaskResponse toResponse(Task task) {
        return new TaskResponse(task.getId(), task.getTitle(), task.getDueDate(), task.isCompleted());
    }
}
