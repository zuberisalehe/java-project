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
 * Mock WhatsApp channel adapter. Handles WHATSAPP channel key when mock mode is active.
 */
@Service
@ConditionalOnProperty(name = "app.notifications.mode", havingValue = "mock", matchIfMissing = true)
public class MockWhatsAppNotificationService implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(MockWhatsAppNotificationService.class);

    @Override
    public Channel channel() {
        return Channel.WHATSAPP;
    }

    @Override
    public NotificationResult send(NotificationRequest request) {
        log.info("[MOCK WHATSAPP] to={} rsvpUrl='{}'",
                request.recipient(), request.rsvpUrl());
        return NotificationResult.sent();
    }
}
