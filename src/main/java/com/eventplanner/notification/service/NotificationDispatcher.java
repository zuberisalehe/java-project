package com.eventplanner.notification.service;

import com.eventplanner.notification.dto.NotificationRequest;
import com.eventplanner.notification.dto.NotificationResult;
import com.eventplanner.notification.entity.Channel;

import java.util.concurrent.CompletableFuture;

/**
 * Dispatcher interface routing notification requests to the appropriate {@link NotificationService}.
 */
public interface NotificationDispatcher {

    /**
     * Dispatches a notification synchronously on the requested channel and records an audit log.
     *
     * @param channel target delivery channel
     * @param request notification payload
     * @return delivery outcome
     */
    NotificationResult dispatch(Channel channel, NotificationRequest request);

    /**
     * Dispatches a notification asynchronously so HTTP threads and main transactions never block.
     *
     * @param channel target delivery channel
     * @param request notification payload
     * @return future resolving to the delivery outcome
     */
    CompletableFuture<NotificationResult> dispatchAsync(Channel channel, NotificationRequest request);
}
