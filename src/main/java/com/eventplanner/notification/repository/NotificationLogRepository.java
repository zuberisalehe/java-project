package com.eventplanner.notification.repository;

import com.eventplanner.notification.entity.NotificationLog;
import com.eventplanner.notification.entity.NotificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link NotificationLog} records.
 */
public interface NotificationLogRepository extends JpaRepository<NotificationLog, Long> {

    /**
     * Counts notification attempts by delivery status.
     *
     * @param status {@code SENT} or {@code FAILED}
     * @return count of matching log entries
     */
    long countByStatus(NotificationStatus status);
}
