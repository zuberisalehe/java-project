package com.eventplanner.guest.service.impl;

import com.eventplanner.event.entity.Event;
import com.eventplanner.event.entity.EventType;
import com.eventplanner.event.repository.EventRepository;
import com.eventplanner.event.service.CalendarService;
import com.eventplanner.event.service.EventMetricsProvider;
import com.eventplanner.guest.entity.Guest;
import com.eventplanner.guest.dto.RemindGuestsRequest;
import com.eventplanner.guest.entity.RsvpStatus;
import com.eventplanner.guest.mapper.GuestMapper;
import com.eventplanner.guest.repository.GuestRepository;
import com.eventplanner.notification.dto.NotificationRequest;
import com.eventplanner.notification.entity.Channel;
import com.eventplanner.notification.dto.NotificationResult;
import com.eventplanner.notification.service.NotificationDispatcher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GuestServiceImplTest {

    @Mock
    private EventRepository eventRepository;
    @Mock
    private GuestRepository guestRepository;
    @Mock
    private EventMetricsProvider metricsProvider;
    @Mock
    private GuestMapper guestMapper;
    @Mock
    private NotificationDispatcher notificationDispatcher;
    @Mock
    private CalendarService calendarService;

    private GuestServiceImpl guestService;

    @BeforeEach
    void setUp() {
        guestService = new GuestServiceImpl(
                eventRepository, guestRepository, metricsProvider, guestMapper,
                notificationDispatcher, calendarService);
    }

    @Test
    void remindersForSelectedGuestsIncludeAlreadyRespondedGuests() {
        Event event = new Event();
        event.setId(12L);
        event.setTitle("Community gathering");
        event.setEventDate(LocalDate.now().plusDays(10));
        Guest guest = new Guest();
        guest.setId(3L);
        guest.setEvent(event);
        guest.setFullName("Asha Mushi");
        guest.setEmail("asha@example.test");
        guest.setStatus(RsvpStatus.ATTENDING);
        guest.setRsvpToken("guest-token");
        when(eventRepository.findByIdAndOwnerId(12L, 4L)).thenReturn(Optional.of(event));
        when(guestRepository.findByEventIdAndIdIn(12L, List.of(3L))).thenReturn(List.of(guest));
        when(guestMapper.buildRsvpUrl("guest-token")).thenReturn("https://example.test/rsvp/guest-token");
        when(notificationDispatcher.dispatch(eq(Channel.EMAIL), any(NotificationRequest.class)))
                .thenReturn(NotificationResult.sent());

        var result = guestService.remindGuests(12L, 4L,
                new RemindGuestsRequest(Channel.EMAIL, List.of(3L)));

        verify(guestRepository).findByEventIdAndIdIn(12L, List.of(3L));
        verify(notificationDispatcher).dispatch(eq(Channel.EMAIL), any(NotificationRequest.class));
        org.junit.jupiter.api.Assertions.assertEquals(1, result.sent());
        org.junit.jupiter.api.Assertions.assertEquals(0, result.failed());
    }

    @Test
    void failedReminderReturnsCopyableRsvpAndWhatsAppFallbackLinks() {
        Event event = new Event();
        event.setId(12L);
        event.setTitle("Community gathering");
        event.setType(EventType.OTHER);
        event.setEventDate(LocalDate.now().plusDays(10));
        Guest guest = new Guest();
        guest.setId(3L);
        guest.setEvent(event);
        guest.setFullName("Asha Mushi");
        guest.setPhone("+255712345678");
        guest.setRsvpToken("guest-token");
        when(eventRepository.findByIdAndOwnerId(12L, 4L)).thenReturn(Optional.of(event));
        when(guestRepository.findByEventIdAndStatusIn(
                12L, EnumSet.of(RsvpStatus.PENDING, RsvpStatus.MAYBE))).thenReturn(List.of(guest));
        when(guestMapper.buildRsvpUrl("guest-token")).thenReturn("https://example.test/rsvp/guest-token");
        when(guestMapper.buildWhatsAppUrl(guest, event))
                .thenReturn("https://wa.me/255712345678?text=invitation");
        when(notificationDispatcher.dispatch(eq(Channel.SMS),
                any(NotificationRequest.class)))
                .thenReturn(NotificationResult.failed("provider offline"));

        var result = guestService.remindGuests(12L, 4L, new RemindGuestsRequest(Channel.SMS, null));

        assertEquals(1, result.failed());
        assertEquals("https://example.test/rsvp/guest-token", result.failures().get(0).rsvpUrl());
        assertEquals("https://wa.me/255712345678?text=invitation",
                result.failures().get(0).whatsappUrl());
    }
}
