package com.eventplanner.notification.service;

import com.eventplanner.notification.dto.NotificationRequest;
import com.eventplanner.notification.dto.NotificationResult;
import com.eventplanner.notification.entity.Channel;

/**
 * Strategy interface for sending notifications over a specific {@link Channel}.
 * Implementations must never throw unchecked exceptions to callers; failures are
 * returned as {@link NotificationResult#failed(String)}.
 */
public interface NotificationService {

    /**
     * Returns the channel handled by this strategy implementation.
     *
     * @return notification channel
     */
    Channel channel();

    /**
     * Delivers a notification synchronously or via an underlying adapter.
     *
     * @param request notification payload
     * @return delivery result ({@code SENT} or {@code FAILED})
     */
    NotificationResult send(NotificationRequest request);
}
