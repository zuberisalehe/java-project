package com.eventplanner.event.service.impl;

import com.eventplanner.event.dto.CalendarLinkResponse;
import com.eventplanner.event.entity.Event;
import com.eventplanner.event.repository.EventRepository;
import com.eventplanner.event.service.CalendarService;
import com.eventplanner.config.AppProperties;
import com.eventplanner.shared.entity.BaseEntity;
import com.eventplanner.shared.exception.ResourceNotFoundException;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Default {@link CalendarService} implementation generating RFC 5545 {@code .ics} files
 * with a 1-day (1440-minute) reminder and safe fallback when Google Calendar is not connected.
 */
@Service
@Transactional(readOnly = true)
public class IcsCalendarServiceImpl implements CalendarService {

    private static final Logger log = LoggerFactory.getLogger(IcsCalendarServiceImpl.class);
    private static final DateTimeFormatter ICS_UTC_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'");

    private final EventRepository eventRepository;
    private final RestClient calendarClient;
    private final AppProperties appProperties;

    public IcsCalendarServiceImpl(
            EventRepository eventRepository,
            RestClient.Builder restClientBuilder,
            AppProperties appProperties) {
        this.eventRepository = eventRepository;
        this.appProperties = appProperties;
        this.calendarClient = restClientBuilder
                .baseUrl(appProperties.getCalendar().getGoogle().getApiUrl())
                .build();
    }

    @Override
    public byte[] generateIcs(Long eventId, Long userId) {
        Event event = eventRepository.findByIdAndOwnerId(eventId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        return generateIcsForEvent(event);
    }

    @Override
    public byte[] generateIcsForEvent(Event event) {
        LocalTime time = event.getEventTime() != null ? event.getEventTime() : LocalTime.of(9, 0);
        LocalDateTime localStart = LocalDateTime.of(event.getEventDate(), time);
        ZonedDateTime startUtc = localStart.atZone(BaseEntity.BUSINESS_ZONE).withZoneSameInstant(ZoneOffset.UTC);
        ZonedDateTime endUtc = startUtc.plusHours(4);
        ZonedDateTime nowUtc = ZonedDateTime.now(ZoneOffset.UTC);

        StringBuilder sb = new StringBuilder();
        sb.append("BEGIN:VCALENDAR\r\n");
        sb.append("VERSION:2.0\r\n");
        sb.append("PRODID:-//EventPlanner//Tanzania Event Planner//EN\r\n");
        sb.append("CALSCALE:GREGORIAN\r\n");
        sb.append("METHOD:PUBLISH\r\n");
        sb.append("BEGIN:VEVENT\r\n");
        sb.append("UID:event-").append(event.getId()).append("@eventplanner.local\r\n");
        sb.append("DTSTAMP:").append(ICS_UTC_FORMAT.format(nowUtc)).append("\r\n");
        sb.append("DTSTART:").append(ICS_UTC_FORMAT.format(startUtc)).append("\r\n");
        sb.append("DTEND:").append(ICS_UTC_FORMAT.format(endUtc)).append("\r\n");
        sb.append("SUMMARY:").append(escapeIcs(event.getTitle())).append("\r\n");
        if (event.getLocation() != null && !event.getLocation().isBlank()) {
            sb.append("LOCATION:").append(escapeIcs(event.getLocation())).append("\r\n");
        }
        if (event.getDescription() != null && !event.getDescription().isBlank()) {
            sb.append("DESCRIPTION:").append(escapeIcs(event.getDescription())).append("\r\n");
        }
        sb.append("BEGIN:VALARM\r\n");
        sb.append("TRIGGER:-PT1440M\r\n");
        sb.append("ACTION:DISPLAY\r\n");
        sb.append("DESCRIPTION:Reminder for ").append(escapeIcs(event.getTitle())).append("\r\n");
        sb.append("END:VALARM\r\n");
        sb.append("END:VEVENT\r\n");
        sb.append("END:VCALENDAR\r\n");
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public CalendarLinkResponse addToGoogleCalendar(Long eventId, Long userId, String accessToken) {
        Event event = eventRepository.findByIdAndOwnerId(eventId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        if (!appProperties.getCalendar().getGoogle().isEnabled()
                || accessToken == null || accessToken.isBlank()) {
            return icsFallback(eventId);
        }

        LocalTime time = event.getEventTime() != null ? event.getEventTime() : LocalTime.of(9, 0);
        ZonedDateTime start = LocalDateTime.of(event.getEventDate(), time).atZone(BaseEntity.BUSINESS_ZONE);
        ZonedDateTime end = start.plusHours(4);
        Map<String, Object> startObject = Map.of(
                "dateTime", OffsetDateTime.ofInstant(start.toInstant(), start.getZone()).toString(),
                "timeZone", BaseEntity.BUSINESS_ZONE.getId());
        Map<String, Object> endObject = Map.of(
                "dateTime", OffsetDateTime.ofInstant(end.toInstant(), end.getZone()).toString(),
                "timeZone", BaseEntity.BUSINESS_ZONE.getId());
        Map<String, Object> eventBody = new LinkedHashMap<>();
        eventBody.put("summary", event.getTitle());
        eventBody.put("location", event.getLocation());
        eventBody.put("description", event.getDescription());
        eventBody.put("start", startObject);
        eventBody.put("end", endObject);
        eventBody.put("reminders", Map.of(
                "useDefault", false,
                "overrides", java.util.List.of(Map.of("method", "popup", "minutes", 1440))));

        try {
            JsonNode created = calendarClient.post()
                    .uri("/calendars/primary/events")
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(eventBody)
                    .retrieve()
                    .body(JsonNode.class);
            if (created == null || created.path("id").asText().isBlank()
                    || created.path("htmlLink").asText().isBlank()) {
                log.warn("Google Calendar returned an incomplete event response for eventId={}", eventId);
                return icsFallback(eventId);
            }
            return new CalendarLinkResponse(
                    created.path("id").asText(),
                    created.path("htmlLink").asText(),
                    false);
        } catch (RestClientException ex) {
            log.warn("Google Calendar request failed for eventId={}: {}",
                    eventId, ex.getClass().getSimpleName());
            return icsFallback(eventId);
        }
    }

    private CalendarLinkResponse icsFallback(Long eventId) {
        return new CalendarLinkResponse(null, "/events/" + eventId + "/calendar.ics", true);
    }

    private String escapeIcs(String value) {
        return value
                .replace("\\", "\\\\")
                .replace(";", "\\;")
                .replace(",", "\\,")
                .replace("\r\n", "\\n")
                .replace("\n", "\\n");
    }
}
