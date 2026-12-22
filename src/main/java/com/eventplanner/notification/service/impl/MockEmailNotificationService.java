package com.eventplanner.notification.service.impl;

import com.eventplanner.notification.dto.NotificationRequest;
import com.eventplanner.notification.dto.NotificationResult;
import com.eventplanner.notification.entity.Channel;
import com.eventplanner.notification.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * Mock Email channel adapter. Handles EMAIL channel key when mock mode is active.
 */
@Service
@ConditionalOnProperty(name = "app.notifications.mode", havingValue = "mock", matchIfMissing = true)
public class MockEmailNotificationService implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(MockEmailNotificationService.class);

    @Override
    public Channel channel() {
        return Channel.EMAIL;
    }

    @Override
    public NotificationResult send(NotificationRequest request) {
        log.info("[MOCK EMAIL] to={} subject='{}' html={}",
                request.recipient(), request.subject(), request.html());
        return NotificationResult.sent();
    }
}
