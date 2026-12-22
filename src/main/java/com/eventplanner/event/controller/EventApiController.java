package com.eventplanner.event.controller;

import com.eventplanner.auth.service.CurrentUserService;
import com.eventplanner.event.dto.CalendarLinkResponse;
import com.eventplanner.event.dto.DashboardStatsResponse;
import com.eventplanner.event.dto.EventRequest;
import com.eventplanner.event.dto.EventResponse;
import com.eventplanner.event.dto.EventSummaryResponse;
import com.eventplanner.event.entity.EventStatus;
import com.eventplanner.event.entity.EventType;
import com.eventplanner.event.service.CalendarService;
import com.eventplanner.event.service.EventService;
import com.eventplanner.shared.dto.PageResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.LocalDate;

/**
 * Stateless REST controller for organizer event CRUD, filtering, dashboard stats, and calendar export.
 */
@RestController
@RequestMapping("/api/events")
public class EventApiController {

    private final EventService eventService;
    private final CalendarService calendarService;
    private final CurrentUserService currentUserService;

    public EventApiController(
            EventService eventService,
            CalendarService calendarService,
            CurrentUserService currentUserService) {
        this.eventService = eventService;
        this.calendarService = calendarService;
        this.currentUserService = currentUserService;
    }

    /**
     * Lists and filters the authenticated user's events, paginated at 10 items per page by default.
     */
    @GetMapping
    public PageResponse<EventSummaryResponse> listEvents(
            Authentication authentication,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) EventType type,
            @RequestParam(required = false) EventStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Long userId = currentUserService.requireUserId(authentication);
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100));
        return eventService.searchEvents(userId, q, type, status, from, to, pageable);
    }

    /**
     * Returns dashboard overview metrics for the authenticated organizer.
     */
    @GetMapping("/dashboard-stats")
    public DashboardStatsResponse dashboardStats(Authentication authentication) {
        Long userId = currentUserService.requireUserId(authentication);
        return eventService.getDashboardStats(userId);
    }

    /**
     * Creates a new event owned by the authenticated user.
     */
    @PostMapping
    public ResponseEntity<EventResponse> createEvent(
            Authentication authentication,
            @Valid @RequestBody EventRequest request) {

        Long userId = currentUserService.requireUserId(authentication);
        EventResponse created = eventService.createEvent(userId, request);
        return ResponseEntity
                .created(URI.create("/api/events/" + created.id()))
                .body(created);
    }

    /**
     * Retrieves a single owned event with live budget, guest, and task summaries.
     */
    @GetMapping("/{id}")
    public EventSummaryResponse getEvent(
            Authentication authentication,
            @PathVariable Long id) {

        Long userId = currentUserService.requireUserId(authentication);
        return eventService.getEvent(id, userId);
    }

    /**
     * Updates an owned event.
     */
    @PutMapping("/{id}")
    public EventResponse updateEvent(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody EventRequest request) {

        Long userId = currentUserService.requireUserId(authentication);
        return eventService.updateEvent(id, userId, request);
    }

    /**
     * Deletes an owned event and cascades to its child items.
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEvent(
            Authentication authentication,
            @PathVariable Long id) {

        Long userId = currentUserService.requireUserId(authentication);
        eventService.deleteEvent(id, userId);
    }

    /**
     * Syncs the event to Google Calendar or returns an {@code .ics} fallback link.
     */
    @PostMapping("/{id}/calendar")
    public CalendarLinkResponse addToCalendar(
            Authentication authentication,
            @PathVariable Long id,
            @RequestHeader(value = "X-Google-Access-Token", required = false) String googleAccessToken) {

        Long userId = currentUserService.requireUserId(authentication);
        return calendarService.addToGoogleCalendar(id, userId, googleAccessToken);
    }

    /**
     * Downloads the event as an RFC 5545 {@code .ics} calendar file.
     */
    @GetMapping("/{id}/calendar.ics")
    public ResponseEntity<byte[]> downloadIcs(
            Authentication authentication,
            @PathVariable Long id) {

        Long userId = currentUserService.requireUserId(authentication);
        byte[] icsBytes = calendarService.generateIcs(id, userId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"event-" + id + ".ics\"")
                .contentType(MediaType.parseMediaType("text/calendar; charset=utf-8"))
                .body(icsBytes);
    }
}
