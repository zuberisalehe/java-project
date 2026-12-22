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
 * Mock {@link NotificationService} used in development and demo mode.
 * Logs notification payloads to SLF4J instead of contacting external providers.
 * Active when {@code app.notifications.mode=mock} (the default).
 *
 * <p>Implements all three channels (SMS, EMAIL, WHATSAPP) so a single instance
 * satisfies every channel key registered in {@link NotificationDispatcherImpl}.</p>
 */
@Service
@ConditionalOnProperty(name = "app.notifications.mode", havingValue = "mock", matchIfMissing = true)
public class MockNotificationService implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(MockNotificationService.class);

    /**
     * Returns {@link Channel#SMS} as the primary channel for dispatcher key registration.
     * Additional channel registration is handled through overriding subclasses or by the
     * dispatcher using the first registered bean for missing channels.
     */
    @Override
    public Channel channel() {
        return Channel.SMS;
    }

    @Override
    public NotificationResult send(NotificationRequest request) {
        log.info("[MOCK {}] to={} subject='{}' body='{}'",
                request.channel(),
                request.recipient(),
                request.subject() != null ? request.subject() : "(no subject)",
                truncate(request.body(), 120));
        return NotificationResult.sent();
    }

    private String truncate(String text, int max) {
        if (text == null) return "(null)";
        return text.length() > max ? text.substring(0, max) + "..." : text;
    }
}
