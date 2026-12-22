package com.eventplanner.event.controller;

import com.eventplanner.auth.service.CurrentUserService;
import com.eventplanner.budget.dto.ExpenseForm;
import com.eventplanner.budget.entity.ExpenseCategory;
import com.eventplanner.budget.service.BudgetService;
import com.eventplanner.event.dto.EventForm;
import com.eventplanner.event.dto.EventResponse;
import com.eventplanner.event.dto.EventSummaryResponse;
import com.eventplanner.event.entity.EventStatus;
import com.eventplanner.event.entity.EventType;
import com.eventplanner.event.service.CalendarService;
import com.eventplanner.event.service.EventService;
import com.eventplanner.guest.dto.GuestForm;
import com.eventplanner.guest.entity.RsvpStatus;
import com.eventplanner.guest.service.GuestService;
import com.eventplanner.notification.entity.Channel;
import com.eventplanner.report.service.EventReportService;
import com.eventplanner.shared.dto.PageResponse;
import com.eventplanner.shared.exception.BusinessValidationException;
import com.eventplanner.task.dto.TaskForm;
import com.eventplanner.task.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
/**
 * Thymeleaf MVC controller for event listing, creation, editing, detail tabs, and deletion.
 */
@Controller
@RequestMapping("/events")
public class EventController {

    private final EventService eventService;
    private final BudgetService budgetService;
    private final CalendarService calendarService;
    private final CurrentUserService currentUserService;
    private final GuestService guestService;
    private final EventReportService eventReportService;
    private final TaskService taskService;

    public EventController(
            EventService eventService,
            BudgetService budgetService,
            CalendarService calendarService,
            CurrentUserService currentUserService,
            GuestService guestService,
            EventReportService eventReportService,
            TaskService taskService) {
        this.eventService = eventService;
        this.budgetService = budgetService;
        this.calendarService = calendarService;
        this.currentUserService = currentUserService;
        this.guestService = guestService;
        this.eventReportService = eventReportService;
        this.taskService = taskService;
    }

    /**
     * Lists and filters the authenticated user's events (10 per page).
     */
    @GetMapping
    public String listEvents(
            Authentication authentication,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) EventType type,
            @RequestParam(required = false) EventStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            Model model) {

        Long userId = currentUserService.requireUserId(authentication);
        PageResponse<EventSummaryResponse> events = eventService.searchEvents(
                userId, q, type, status, from, to, PageRequest.of(Math.max(0, page), 10));

        model.addAttribute("events", events);
        model.addAttribute("eventTypes", EventType.values());
        model.addAttribute("eventStatuses", EventStatus.values());
        model.addAttribute("q", q);
        model.addAttribute("selectedType", type);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        return "events/list";
    }

    /**
     * Shows the Create Event form.
     */
    @GetMapping("/new")
    public String newEventForm(Model model) {
        if (!model.containsAttribute("eventForm")) {
            model.addAttribute("eventForm", new EventForm());
        }
        model.addAttribute("eventTypes", EventType.values());
        model.addAttribute("isEdit", false);
        return "events/form";
    }

    /**
     * Processes Create Event submission.
     */
    @PostMapping
    public String createEvent(
            Authentication authentication,
            @Valid @ModelAttribute("eventForm") EventForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("eventTypes", EventType.values());
            model.addAttribute("isEdit", false);
            return "events/form";
        }

        Long userId = currentUserService.requireUserId(authentication);
        try {
            EventResponse created = eventService.createEvent(userId, form.toRequest());
            redirectAttributes.addFlashAttribute("successMessage", "Event created successfully.");
            return "redirect:/events/" + created.id();
        } catch (BusinessValidationException ex) {
            String field = ex.getField() != null ? ex.getField() : "title";
            bindingResult.rejectValue(field, "invalid", ex.getMessage());
            model.addAttribute("eventTypes", EventType.values());
            model.addAttribute("isEdit", false);
            return "events/form";
        }
    }

    /**
     * Renders the Event Detail view with Overview, Budget, and Guests tabs.
     */
    @GetMapping("/{id}")
    public String eventDetail(
            Authentication authentication,
            @PathVariable Long id,
            @RequestParam(defaultValue = "overview") String tab,
            @RequestParam(required = false) String guestQ,
            @RequestParam(required = false) RsvpStatus guestStatus,
            @RequestParam(defaultValue = "0") int guestPage,
            Model model) {

        Long userId = currentUserService.requireUserId(authentication);
        EventSummaryResponse event = eventService.getEvent(id, userId);

        model.addAttribute("event", event);
        model.addAttribute("activeTab", tab);
        model.addAttribute("tasks", taskService.listTasks(id, userId));
        if (!model.containsAttribute("taskForm")) {
            model.addAttribute("taskForm", new TaskForm());
        }
        model.addAttribute("budgetItems", budgetService.listExpenses(id, userId));
        model.addAttribute("expenseCategories", ExpenseCategory.values());
        if (!model.containsAttribute("expenseForm")) {
            model.addAttribute("expenseForm", new ExpenseForm());
        }
        if ("guests".equals(tab)) {
            model.addAttribute("guestPage", guestService.listGuests(
                    id, userId, guestQ, guestStatus, PageRequest.of(Math.max(0, guestPage), 50)));
            model.addAttribute("guestStats", guestService.getStats(id, userId));
        } else {
            model.addAttribute("guestPage", null);
            model.addAttribute("guestStats", event.guests());
        }
        model.addAttribute("guestQ", guestQ);
        model.addAttribute("guestStatus", guestStatus);
        model.addAttribute("rsvpStatuses", RsvpStatus.values());
        model.addAttribute("notificationChannels", Channel.values());
        if (!model.containsAttribute("guestForm")) {
            model.addAttribute("guestForm", new GuestForm());
        }
        return "events/detail";
    }

    @PostMapping("/{eventId}/tasks")
    public String createTask(
            Authentication authentication,
            @PathVariable Long eventId,
            @Valid @ModelAttribute("taskForm") TaskForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("taskError", "Enter a task title up to 200 characters.");
            return "redirect:/events/" + eventId;
        }
        Long userId = currentUserService.requireUserId(authentication);
        taskService.createTask(eventId, userId, form.toRequest());
        redirectAttributes.addFlashAttribute("successMessage", "Task added.");
        return "redirect:/events/" + eventId;
    }

    @PostMapping("/{eventId}/tasks/{taskId}")
    public String updateTask(
            Authentication authentication,
            @PathVariable Long eventId,
            @PathVariable Long taskId,
            @Valid @ModelAttribute("taskForm") TaskForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("taskError", "Enter a task title up to 200 characters.");
            return "redirect:/events/" + eventId;
        }
        Long userId = currentUserService.requireUserId(authentication);
        taskService.updateTask(taskId, userId, form.toRequest());
        redirectAttributes.addFlashAttribute("successMessage", "Task updated.");
        return "redirect:/events/" + eventId;
    }

    @PostMapping("/{eventId}/tasks/{taskId}/delete")
    public String deleteTask(
            Authentication authentication,
            @PathVariable Long eventId,
            @PathVariable Long taskId,
            RedirectAttributes redirectAttributes) {
        Long userId = currentUserService.requireUserId(authentication);
        taskService.deleteTask(taskId, userId);
        redirectAttributes.addFlashAttribute("successMessage", "Task deleted.");
        return "redirect:/events/" + eventId;
    }

    /**
     * Shows the Edit Event form pre-populated with owned event values.
     */
    @GetMapping("/{id}/edit")
    public String editEventForm(
            Authentication authentication,
            @PathVariable Long id,
            Model model) {

        Long userId = currentUserService.requireUserId(authentication);
        EventSummaryResponse summary = eventService.getEvent(id, userId);

        EventForm form = new EventForm();
        form.setTitle(summary.title());
        form.setType(summary.type());
        form.setEventDate(summary.eventDate());
        form.setEventTime(summary.eventTime());
        form.setLocation(summary.location());
        form.setDescription(summary.description());
        form.setTotalBudget(summary.totalBudget());

        model.addAttribute("eventForm", form);
        model.addAttribute("eventId", id);
        model.addAttribute("eventTypes", EventType.values());
        model.addAttribute("isEdit", true);
        return "events/form";
    }

    /**
     * Processes Edit Event submission.
     */
    @PostMapping("/{id}")
    public String updateEvent(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @ModelAttribute("eventForm") EventForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("eventId", id);
            model.addAttribute("eventTypes", EventType.values());
            model.addAttribute("isEdit", true);
            return "events/form";
        }

        Long userId = currentUserService.requireUserId(authentication);
        try {
            eventService.updateEvent(id, userId, form.toRequest());
            redirectAttributes.addFlashAttribute("successMessage", "Event updated successfully.");
            return "redirect:/events/" + id;
        } catch (BusinessValidationException ex) {
            String field = ex.getField() != null ? ex.getField() : "title";
            bindingResult.rejectValue(field, "invalid", ex.getMessage());
            model.addAttribute("eventId", id);
            model.addAttribute("eventTypes", EventType.values());
            model.addAttribute("isEdit", true);
            return "events/form";
        }
    }

    /**
     * Deletes an owned event and redirects to the dashboard.
     */
    @PostMapping("/{id}/delete")
    public String deleteEvent(
            Authentication authentication,
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        Long userId = currentUserService.requireUserId(authentication);
        eventService.deleteEvent(id, userId);
        redirectAttributes.addFlashAttribute("successMessage", "Event and all related records deleted.");
        return "redirect:/dashboard";
    }

    /**
     * Downloads an {@code .ics} calendar invite for the owned event.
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

    @GetMapping("/{id}/budget/report.pdf")
    public ResponseEntity<byte[]> downloadBudgetReport(
            Authentication authentication,
            @PathVariable Long id) {
        Long userId = currentUserService.requireUserId(authentication);
        byte[] report = eventReportService.budgetPdf(id, userId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"event-" + id + "-budget.pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(report);
    }
}
