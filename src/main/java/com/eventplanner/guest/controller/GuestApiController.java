package com.eventplanner.guest.controller;

import com.eventplanner.auth.service.CurrentUserService;
import com.eventplanner.guest.dto.CsvImportResultResponse;
import com.eventplanner.guest.dto.GuestRequest;
import com.eventplanner.guest.dto.GuestResponse;
import com.eventplanner.guest.dto.GuestStatsResponse;
import com.eventplanner.guest.dto.RemindGuestsRequest;
import com.eventplanner.guest.dto.RemindGuestsResponse;
import com.eventplanner.guest.dto.RsvpSubmitRequest;
import com.eventplanner.guest.entity.RsvpStatus;
import com.eventplanner.guest.service.GuestService;
import com.eventplanner.notification.entity.Channel;
import com.eventplanner.report.service.EventReportService;
import com.eventplanner.shared.dto.PageResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;

@RestController
@RequestMapping("/api")
public class GuestApiController {

    private final GuestService guestService;
    private final EventReportService eventReportService;
    private final CurrentUserService currentUserService;

    public GuestApiController(
            GuestService guestService,
            EventReportService eventReportService,
            CurrentUserService currentUserService) {
        this.guestService = guestService;
        this.eventReportService = eventReportService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/events/{eventId}/guests")
    public PageResponse<GuestResponse> listGuests(
            Authentication authentication,
            @PathVariable Long eventId,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) RsvpStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50));
        return guestService.listGuests(
                eventId, currentUserService.requireUserId(authentication), q, status, pageable);
    }

    @PostMapping("/events/{eventId}/guests")
    public ResponseEntity<GuestResponse> addGuest(
            Authentication authentication,
            @PathVariable Long eventId,
            @Valid @RequestBody GuestRequest request) {
        GuestResponse created = guestService.addGuest(
                eventId, currentUserService.requireUserId(authentication), request);
        return ResponseEntity.created(URI.create("/api/guests/" + created.id())).body(created);
    }

    @PostMapping(value = "/events/{eventId}/guests/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CsvImportResultResponse importGuests(
            Authentication authentication,
            @PathVariable Long eventId,
            @RequestParam("file") MultipartFile file) {
        return guestService.importCsv(
                eventId, currentUserService.requireUserId(authentication), file);
    }

    @PutMapping("/guests/{guestId}")
    public GuestResponse updateGuest(
            Authentication authentication,
            @PathVariable Long guestId,
            @Valid @RequestBody GuestRequest request) {
        return guestService.updateGuest(
                guestId, currentUserService.requireUserId(authentication), request);
    }

    @DeleteMapping("/guests/{guestId}")
    public ResponseEntity<Void> deleteGuest(
            Authentication authentication,
            @PathVariable Long guestId) {
        guestService.deleteGuest(guestId, currentUserService.requireUserId(authentication));
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/guests/{guestId}/rsvp")
    public GuestResponse recordManualRsvp(
            Authentication authentication,
            @PathVariable Long guestId,
            @Valid @RequestBody RsvpSubmitRequest request) {
        return guestService.recordManualRsvp(
                guestId, currentUserService.requireUserId(authentication), request);
    }

    @GetMapping("/events/{eventId}/guests/stats")
    public GuestStatsResponse guestStats(
            Authentication authentication,
            @PathVariable Long eventId) {
        return guestService.getStats(eventId, currentUserService.requireUserId(authentication));
    }

    @PostMapping("/events/{eventId}/guests/remind")
    public RemindGuestsResponse remindGuests(
            Authentication authentication,
            @PathVariable Long eventId,
            @Valid @RequestBody RemindGuestsRequest request) {
        return guestService.remindGuests(
                eventId, currentUserService.requireUserId(authentication), request);
    }

    @GetMapping("/events/{eventId}/guests/export")
    public ResponseEntity<byte[]> exportGuests(
            Authentication authentication,
            @PathVariable Long eventId,
            @RequestParam(defaultValue = "pdf") String format,
            @RequestParam(required = false) RsvpStatus status) {
        Long userId = currentUserService.requireUserId(authentication);
        boolean excel = "xlsx".equalsIgnoreCase(format);
        byte[] report = eventReportService.guestExport(eventId, userId, format, status);
        String extension = excel ? "xlsx" : "pdf";
        MediaType contentType = excel
                ? MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                : MediaType.APPLICATION_PDF;
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"event-" + eventId + "-guests." + extension + "\"")
                .contentType(contentType)
                .body(report);
    }
}
