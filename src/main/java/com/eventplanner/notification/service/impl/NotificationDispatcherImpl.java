package com.eventplanner.notification.service.impl;

import com.eventplanner.notification.dto.NotificationRequest;
import com.eventplanner.notification.dto.NotificationResult;
import com.eventplanner.notification.entity.Channel;
import com.eventplanner.notification.entity.NotificationLog;
import com.eventplanner.notification.entity.NotificationStatus;
import com.eventplanner.notification.repository.NotificationLogRepository;
import com.eventplanner.notification.service.NotificationDispatcher;
import com.eventplanner.notification.service.NotificationService;
import org.springframework.dao.DataAccessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * Concrete {@link NotificationDispatcher} that routes notifications to the appropriate
 * {@link NotificationService} implementation using the Strategy + Factory patterns,
 * and persists an audit log entry for every delivery attempt.
 */
@Component
public class NotificationDispatcherImpl implements NotificationDispatcher {

    private static final Logger log = LoggerFactory.getLogger(NotificationDispatcherImpl.class);

    private final Map<Channel, NotificationService> byChannel;
    private final NotificationLogRepository logRepository;

    public NotificationDispatcherImpl(
            List<NotificationService> services,
            NotificationLogRepository logRepository) {
        this.byChannel = services.stream()
                .collect(Collectors.toMap(NotificationService::channel, s -> s));
        this.logRepository = logRepository;
        log.info("NotificationDispatcher registered channels: {}", this.byChannel.keySet());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public NotificationResult dispatch(Channel channel, NotificationRequest request) {
        NotificationService service = byChannel.get(channel);
        if (service == null) {
            log.warn("No NotificationService registered for channel: {}", channel);
            NotificationResult result = NotificationResult.failed("Channel not supported: " + channel);
            persistLog(request, result);
            return result;
        }
        NotificationResult result = service.send(request);
        persistLog(request, result);
        return result;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Async("notificationExecutor")
    public CompletableFuture<NotificationResult> dispatchAsync(Channel channel,
                                                               NotificationRequest request) {
        return CompletableFuture.completedFuture(dispatch(channel, request));
    }

    private void persistLog(NotificationRequest request, NotificationResult result) {
        try {
            NotificationLog entry = new NotificationLog();
            entry.setEventId(request.eventId());
            entry.setGuestId(request.guestId());
            entry.setChannel(request.channel());
            entry.setStatus(result.isSent() ? NotificationStatus.SENT : NotificationStatus.FAILED);
            entry.setRecipient(truncate(request.recipient(), 150));
            entry.setFailureReason(result.isSent() ? null : truncate(result.reason(), 500));
            logRepository.save(entry);
        } catch (DataAccessException ex) {
            log.error("Failed to persist notification log for eventId={}", request.eventId(), ex);
            throw new IllegalStateException("Notification outcome could not be recorded", ex);
        }
    }

    private String truncate(String value, int maxLength) {
        if (value == null) return null;
        return value.length() > maxLength ? value.substring(0, maxLength) : value;
    }
}
