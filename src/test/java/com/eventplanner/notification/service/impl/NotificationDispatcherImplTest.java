package com.eventplanner.notification.service.impl;

import com.eventplanner.notification.dto.NotificationRequest;
import com.eventplanner.notification.dto.NotificationResult;
import com.eventplanner.notification.entity.Channel;
import com.eventplanner.notification.repository.NotificationLogRepository;
import com.eventplanner.notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class NotificationDispatcherImplTest {

    @Test
    void auditPersistenceFailureIsNotReportedAsSuccessfulDelivery() {
        NotificationService service = mock(NotificationService.class);
        NotificationLogRepository logRepository = mock(NotificationLogRepository.class);
        when(service.channel()).thenReturn(Channel.SMS);
        when(service.send(org.mockito.ArgumentMatchers.any())).thenReturn(NotificationResult.sent());
        when(logRepository.save(org.mockito.ArgumentMatchers.any()))
                .thenThrow(new DataAccessResourceFailureException("database unavailable"));
        NotificationDispatcherImpl dispatcher =
                new NotificationDispatcherImpl(List.of(service), logRepository);
        NotificationRequest request = new NotificationRequest(
                7L, 3L, Channel.SMS, "+255712345678", null, "Invite", false,
                "Asha", "Wedding", "https://example.test/rsvp/token", null);

        assertThrows(IllegalStateException.class, () -> dispatcher.dispatch(Channel.SMS, request));
    }
}
