package com.eventplanner.guest.controller;

import com.eventplanner.auth.service.CurrentUserService;
import com.eventplanner.guest.dto.GuestForm;
import com.eventplanner.guest.dto.RemindGuestsRequest;
import com.eventplanner.guest.entity.RsvpStatus;
import com.eventplanner.guest.exception.DuplicateGuestPhoneException;
import com.eventplanner.guest.service.GuestService;
import com.eventplanner.notification.entity.Channel;
import com.eventplanner.report.service.EventReportService;
import com.eventplanner.shared.exception.BusinessValidationException;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/events/{eventId}/guests")
public class GuestController {

    private static final Logger log = LoggerFactory.getLogger(GuestController.class);

    private final GuestService guestService;
    private final EventReportService eventReportService;
    private final CurrentUserService currentUserService;

    public GuestController(
            GuestService guestService,
            EventReportService eventReportService,
            CurrentUserService currentUserService) {
        this.guestService = guestService;
        this.eventReportService = eventReportService;
        this.currentUserService = currentUserService;
    }

    @PostMapping
    public String addGuest(
            Authentication authentication,
            @PathVariable Long eventId,
            @Valid @ModelAttribute("guestForm") GuestForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please check the guest details.");
            return guestTab(eventId);
        }
        try {
            guestService.addGuest(eventId, currentUserService.requireUserId(authentication), form.toRequest());
            redirectAttributes.addFlashAttribute("successMessage", "Guest added.");
        } catch (DuplicateGuestPhoneException | BusinessValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return guestTab(eventId);
    }

    @PostMapping("/{guestId}/edit")
    public String updateGuest(
            Authentication authentication,
            @PathVariable Long eventId,
            @PathVariable Long guestId,
            @Valid @ModelAttribute("guestForm") GuestForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please check the guest details.");
            return guestTab(eventId);
        }
        try {
            guestService.updateGuest(
                    guestId, currentUserService.requireUserId(authentication), form.toRequest());
            redirectAttributes.addFlashAttribute("successMessage", "Guest updated.");
        } catch (DuplicateGuestPhoneException | BusinessValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return guestTab(eventId);
    }

    @PostMapping("/{guestId}/delete")
    public String deleteGuest(
            Authentication authentication,
            @PathVariable Long eventId,
            @PathVariable Long guestId,
            RedirectAttributes redirectAttributes) {
        guestService.deleteGuest(guestId, currentUserService.requireUserId(authentication));
        redirectAttributes.addFlashAttribute("successMessage", "Guest removed.");
        return guestTab(eventId);
    }

    @PostMapping("/import")
    public String importGuests(
            Authentication authentication,
            @PathVariable Long eventId,
            @RequestParam("file") MultipartFile file,
            RedirectAttributes redirectAttributes) {
        try {
            redirectAttributes.addFlashAttribute("csvImportResult", guestService.importCsv(
                    eventId, currentUserService.requireUserId(authentication), file));
        } catch (BusinessValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return guestTab(eventId);
    }

    @PostMapping("/remind")
    public String remindGuests(
            Authentication authentication,
            @PathVariable Long eventId,
            @RequestParam Channel channel,
            @RequestParam(required = false) List<Long> guestIds,
            RedirectAttributes redirectAttributes) {
        log.info("RSVP reminder request eventId={} channel={} selectedGuestCount={}",
                eventId, channel, guestIds == null ? 0 : guestIds.size());
        var result = guestService.remindGuests(
                eventId,
                currentUserService.requireUserId(authentication),
                new RemindGuestsRequest(channel, guestIds));
        log.info("RSVP reminder result eventId={} channel={} sent={} failed={}",
                eventId, channel, result.sent(), result.failed());
        redirectAttributes.addFlashAttribute("reminderResult", result);
        return guestTab(eventId);
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportGuests(
            Authentication authentication,
            @PathVariable Long eventId,
            @RequestParam(defaultValue = "pdf") String format,
            @RequestParam(required = false) RsvpStatus status) {
        Long userId = currentUserService.requireUserId(authentication);
        boolean excel = "xlsx".equalsIgnoreCase(format);
        byte[] report = eventReportService.guestExport(eventId, userId, format, status);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"event-" + eventId + "-guests." + (excel ? "xlsx" : "pdf") + "\"")
                .contentType(excel
                        ? MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                        : MediaType.APPLICATION_PDF)
                .body(report);
    }

    private String guestTab(Long eventId) {
        return "redirect:/events/" + eventId + "?tab=guests";
    }
}
