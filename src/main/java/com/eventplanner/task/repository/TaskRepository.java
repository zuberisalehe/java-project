package com.eventplanner.task.repository;

import com.eventplanner.task.entity.Task;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link Task} checklist items.
 */
public interface TaskRepository extends JpaRepository<Task, Long> {

    /**
     * Lists tasks for an event ordered by completion status, due date, and creation time.
     *
     * @param eventId event identifier
     * @return ordered list of tasks
     */
    List<Task> findByEventIdOrderByCompletedAscDueDateAscCreatedAtAsc(Long eventId);

    /**
     * Finds a task enforcing ownership through the parent event's owner.
     *
     * @param id      task identifier
     * @param ownerId owning user identifier
     * @return optional task with event fetched
     */
    @EntityGraph(attributePaths = "event")
    Optional<Task> findByIdAndEventOwnerId(Long id, Long ownerId);

    /**
     * Counts total checklist tasks for an event.
     *
     * @param eventId event identifier
     * @return total task count
     */
    long countByEventId(Long eventId);

    /**
     * Counts completed checklist tasks for an event.
     *
     * @param eventId event identifier
     * @return completed task count
     */
    long countByEventIdAndCompletedTrue(Long eventId);
}
