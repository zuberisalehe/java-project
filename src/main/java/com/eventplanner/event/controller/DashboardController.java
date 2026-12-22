package com.eventplanner.event.controller;

import com.eventplanner.auth.service.CurrentUserService;
import com.eventplanner.event.dto.DashboardAnalyticsResponse;
import com.eventplanner.event.dto.DashboardStatsResponse;
import com.eventplanner.event.dto.EventSummaryResponse;
import com.eventplanner.event.entity.EventStatus;
import com.eventplanner.event.entity.EventType;
import com.eventplanner.event.service.EventService;
import com.eventplanner.shared.dto.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;

/**
 * Thymeleaf controller rendering the organizer's dashboard with stats cards and event list.
 */
@Controller
public class DashboardController {

    private final EventService eventService;
    private final CurrentUserService currentUserService;

    public DashboardController(EventService eventService, CurrentUserService currentUserService) {
        this.eventService = eventService;
        this.currentUserService = currentUserService;
    }

    /**
     * Renders the organizer dashboard with summary metrics and paginated event cards.
     */
    @GetMapping("/dashboard")
    public String dashboard(
            Authentication authentication,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) EventType type,
            @RequestParam(required = false) EventStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            Model model) {

        Long userId = currentUserService.requireUserId(authentication);
        String displayName = currentUserService.resolveDisplayName(authentication);

        DashboardStatsResponse stats = eventService.getDashboardStats(userId);
        DashboardAnalyticsResponse analytics = eventService.getDashboardAnalytics(userId);
        PageResponse<EventSummaryResponse> events = eventService.searchEvents(
                userId, q, type, status, from, to, PageRequest.of(Math.max(0, page), 10));

        model.addAttribute("displayName", displayName);
        model.addAttribute("stats", stats);
        model.addAttribute("analytics", analytics);
        model.addAttribute("events", events);
        model.addAttribute("eventTypes", EventType.values());
        model.addAttribute("eventStatuses", EventStatus.values());
        model.addAttribute("q", q);
        model.addAttribute("selectedType", type);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        return "dashboard/index";
    }
}
