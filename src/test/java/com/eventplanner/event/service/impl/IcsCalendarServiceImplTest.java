package com.eventplanner.event.service.impl;

import com.eventplanner.config.AppProperties;
import com.eventplanner.event.dto.CalendarLinkResponse;
import com.eventplanner.event.entity.Event;
import com.eventplanner.event.entity.EventType;
import com.eventplanner.event.repository.EventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import org.springframework.http.HttpMethod;
import org.mockito.Mockito;

class IcsCalendarServiceImplTest {

    @Test
    void googleCalendarCreatesEventWithConfiguredReminder() {
        EventRepository eventRepository = Mockito.mock(EventRepository.class);
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://calendar.test/calendars/primary/events"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer google-access-token"))
                .andExpect(jsonPath("$.summary").value("Neema's wedding"))
                .andExpect(jsonPath("$.start.timeZone").value("Africa/Dar_es_Salaam"))
                .andExpect(jsonPath("$.reminders.overrides[0].minutes").value(1440))
                .andRespond(withSuccess("""
                        {"id":"calendar-id","htmlLink":"https://calendar.google.test/event"}
                        """, MediaType.APPLICATION_JSON));
        AppProperties properties = googleCalendarProperties(true);
        IcsCalendarServiceImpl service = new IcsCalendarServiceImpl(eventRepository, builder, properties);
        Event event = event();
        Mockito.when(eventRepository.findByIdAndOwnerId(8L, 4L)).thenReturn(Optional.of(event));

        CalendarLinkResponse response = service.addToGoogleCalendar(8L, 4L, "google-access-token");

        assertEquals("calendar-id", response.calendarEventId());
        assertEquals("https://calendar.google.test/event", response.htmlLink());
        assertEquals(false, response.fallback());
        server.verify();
    }

    @Test
    void googleCalendarOutageReturnsIcsFallback() {
        EventRepository eventRepository = Mockito.mock(EventRepository.class);
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://calendar.test/calendars/primary/events"))
                .andRespond(withServerError());
        IcsCalendarServiceImpl service =
                new IcsCalendarServiceImpl(eventRepository, builder, googleCalendarProperties(true));
        Mockito.when(eventRepository.findByIdAndOwnerId(8L, 4L)).thenReturn(Optional.of(event()));

        CalendarLinkResponse response = service.addToGoogleCalendar(8L, 4L, "google-access-token");

        assertEquals(null, response.calendarEventId());
        assertEquals("/events/8/calendar.ics", response.htmlLink());
        assertEquals(true, response.fallback());
        server.verify();
    }

    @Test
    void disabledGoogleCalendarReturnsIcsFallbackWithoutCallingProvider() {
        EventRepository eventRepository = Mockito.mock(EventRepository.class);
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        IcsCalendarServiceImpl service =
                new IcsCalendarServiceImpl(eventRepository, builder, googleCalendarProperties(false));
        Mockito.when(eventRepository.findByIdAndOwnerId(8L, 4L)).thenReturn(Optional.of(event()));

        CalendarLinkResponse response = service.addToGoogleCalendar(8L, 4L, null);

        assertEquals("/events/8/calendar.ics", response.htmlLink());
        assertEquals(true, response.fallback());
        server.verify();
    }

    private AppProperties googleCalendarProperties(boolean enabled) {
        AppProperties properties = new AppProperties();
        properties.getCalendar().getGoogle().setEnabled(enabled);
        properties.getCalendar().getGoogle().setApiUrl("https://calendar.test");
        return properties;
    }

    private Event event() {
        Event event = new Event();
        event.setId(8L);
        event.setTitle("Neema's wedding");
        event.setType(EventType.WEDDING);
        event.setEventDate(LocalDate.of(2027, 6, 12));
        event.setEventTime(LocalTime.of(14, 30));
        event.setLocation("Dar es Salaam");
        event.setDescription("Celebration");
        event.setTotalBudget(new BigDecimal("1000.00"));
        return event;
    }
}
