package com.eventplanner.guest.service.impl;

import com.eventplanner.event.entity.Event;
import com.eventplanner.event.entity.EventStatus;
import com.eventplanner.event.repository.EventRepository;
import com.eventplanner.event.service.CalendarService;
import com.eventplanner.event.service.EventMetricsProvider;
import com.eventplanner.guest.dto.CsvImportError;
import com.eventplanner.guest.dto.CsvImportResultResponse;
import com.eventplanner.guest.dto.GuestRequest;
import com.eventplanner.guest.dto.GuestResponse;
import com.eventplanner.guest.dto.GuestStatsResponse;
import com.eventplanner.guest.dto.PublicRsvpDetailsResponse;
import com.eventplanner.guest.dto.PublicRsvpSubmitResponse;
import com.eventplanner.guest.dto.RemindGuestsRequest;
import com.eventplanner.guest.dto.RemindGuestsResponse;
import com.eventplanner.guest.dto.ReminderFailure;
import com.eventplanner.guest.dto.RsvpSubmitRequest;
import com.eventplanner.guest.entity.Guest;
import com.eventplanner.guest.entity.RsvpStatus;
import com.eventplanner.guest.exception.DuplicateGuestPhoneException;
import com.eventplanner.guest.exception.EventCompletedRsvpException;
import com.eventplanner.guest.mapper.GuestMapper;
import com.eventplanner.guest.repository.GuestRepository;
import com.eventplanner.guest.service.GuestService;
import com.eventplanner.notification.dto.NotificationRequest;
import com.eventplanner.notification.dto.NotificationResult;
import com.eventplanner.notification.entity.Channel;
import com.eventplanner.notification.service.NotificationDispatcher;
import com.eventplanner.shared.dto.PageResponse;
import com.eventplanner.shared.entity.BaseEntity;
import com.eventplanner.shared.exception.BusinessValidationException;
import com.eventplanner.shared.exception.ResourceNotFoundException;
import com.eventplanner.shared.util.CsvUtil;
import com.eventplanner.shared.util.PhoneUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Concrete implementation of {@link GuestService} handling guest CRUD, phone normalization,
 * UTF-8 CSV imports, reminders with fallback links, and public RSVP submissions.
 */
@Service
@Transactional
public class GuestServiceImpl implements GuestService {

    private static final Logger log = LoggerFactory.getLogger(GuestServiceImpl.class);

    private final EventRepository eventRepository;
    private final GuestRepository guestRepository;
    private final EventMetricsProvider metricsProvider;
    private final GuestMapper guestMapper;
    private final NotificationDispatcher notificationDispatcher;
    private final CalendarService calendarService;

    public GuestServiceImpl(
            EventRepository eventRepository,
            GuestRepository guestRepository,
            EventMetricsProvider metricsProvider,
            GuestMapper guestMapper,
            NotificationDispatcher notificationDispatcher,
            CalendarService calendarService) {
        this.eventRepository = eventRepository;
        this.guestRepository = guestRepository;
        this.metricsProvider = metricsProvider;
        this.guestMapper = guestMapper;
        this.notificationDispatcher = notificationDispatcher;
        this.calendarService = calendarService;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<GuestResponse> listGuests(
            Long eventId,
            Long userId,
            String keyword,
            RsvpStatus status,
            Pageable pageable) {

        eventRepository.findByIdAndOwnerId(eventId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));

        String cleanKeyword = (keyword != null && !keyword.isBlank()) ? keyword.trim() : null;
        Page<GuestResponse> page = guestRepository
                .searchGuests(eventId, cleanKeyword, status, pageable)
                .map(guestMapper::toResponse);

        return PageResponse.from(page);
    }

    @Override
    @Transactional(readOnly = true)
    public GuestStatsResponse getStats(Long eventId, Long userId) {
        eventRepository.findByIdAndOwnerId(eventId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        return metricsProvider.getGuestStats(eventId);
    }

    @Override
    public GuestResponse addGuest(Long eventId, Long userId, GuestRequest request) {
        Event event = eventRepository.findByIdAndOwnerId(eventId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));

        String normalizedPhone = PhoneUtil.normalizeNullable(request.phone());
        if (normalizedPhone != null && guestRepository.existsByEventIdAndPhone(eventId, normalizedPhone)) {
            throw new DuplicateGuestPhoneException(
                    "A guest with phone '" + normalizedPhone + "' already exists for this event.");
        }

        Guest guest = guestMapper.toEntity(request, normalizedPhone, event);
        Guest saved = guestRepository.save(guest);
        log.info("Guest added: id={} eventId={}", saved.getId(), eventId);
        return guestMapper.toResponse(saved);
    }

    @Override
    public GuestResponse updateGuest(Long guestId, Long userId, GuestRequest request) {
        Guest guest = guestRepository.findByIdAndEventOwnerId(guestId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Guest not found"));

        String normalizedPhone = PhoneUtil.normalizeNullable(request.phone());
        Long eventId = guest.getEvent().getId();
        if (normalizedPhone != null
                && guestRepository.existsByEventIdAndPhoneAndIdNot(eventId, normalizedPhone, guestId)) {
            throw new DuplicateGuestPhoneException(
                    "Another guest with phone '" + normalizedPhone + "' already exists for this event.");
        }

        guestMapper.updateEntity(guest, request, normalizedPhone);
        Guest saved = guestRepository.save(guest);
        return guestMapper.toResponse(saved);
    }

    @Override
    public void deleteGuest(Long guestId, Long userId) {
        Guest guest = guestRepository.findByIdAndEventOwnerId(guestId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Guest not found"));
        guestRepository.delete(guest);
        log.info("Guest deleted: id={} eventId={}", guestId, guest.getEvent().getId());
    }

    @Override
    public GuestResponse recordManualRsvp(Long guestId, Long userId, RsvpSubmitRequest request) {
        Guest guest = guestRepository.findByIdAndEventOwnerId(guestId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Guest not found"));

        applyResponse(guest, request);
        Guest saved = guestRepository.save(guest);
        return guestMapper.toResponse(saved);
    }

    @Override
    public CsvImportResultResponse importCsv(Long eventId, Long userId, MultipartFile file) {
        Event event = eventRepository.findByIdAndOwnerId(eventId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));

        if (file == null || file.isEmpty()) {
            throw new BusinessValidationException("file", "Please select a CSV file to upload");
        }

        CsvUtil.CsvParseResult parseResult;
        try {
            parseResult = CsvUtil.parseGuests(file.getInputStream(), file.getSize());
        } catch (IOException ex) {
            throw new BusinessValidationException("file", "Could not read uploaded CSV file");
        }

        Set<String> existingPhones = new HashSet<>(guestRepository.findPhonesByEventId(eventId));
        List<CsvImportError> errors = new ArrayList<>();
        for (CsvUtil.RowError err : parseResult.errors()) {
            errors.add(new CsvImportError(err.row(), err.reason()));
        }

        List<Guest> toPersist = new ArrayList<>();
        for (CsvUtil.ParsedGuestRow row : parseResult.validRows()) {
            if (row.phone() != null && !existingPhones.add(row.phone())) {
                errors.add(new CsvImportError(row.rowNumber(),
                        "Duplicate phone number skipped: " + row.phone()));
                continue;
            }
            Guest g = new Guest();
            g.setEvent(event);
            g.setFullName(row.fullName());
            g.setPhone(row.phone());
            g.setEmail(row.email());
            g.setPartySize(row.partySize());
            g.setStatus(RsvpStatus.PENDING);
            toPersist.add(g);
        }

        if (!toPersist.isEmpty()) {
            guestRepository.saveAll(toPersist);
        }

        int imported = toPersist.size();
        int skipped = errors.size();
        log.info("CSV import completed for eventId={}: imported={} skipped={}", eventId, imported, skipped);
        return new CsvImportResultResponse(imported, skipped, errors);
    }

    @Override
    public RemindGuestsResponse remindGuests(Long eventId, Long userId, RemindGuestsRequest request) {
        Event event = eventRepository.findByIdAndOwnerId(eventId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));

        List<Guest> targets = (request.guestIds() != null && !request.guestIds().isEmpty())
                ? guestRepository.findByEventIdAndIdInAndStatusIn(
                        eventId, request.guestIds(), EnumSet.of(RsvpStatus.PENDING, RsvpStatus.MAYBE))
                : guestRepository.findByEventIdAndStatusIn(
                        eventId, EnumSet.of(RsvpStatus.PENDING, RsvpStatus.MAYBE));

        byte[] icsAttachment = request.channel() == Channel.EMAIL
                ? calendarService.generateIcsForEvent(event)
                : null;

        int sent = 0;
        int failed = 0;
        List<ReminderFailure> failures = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now(BaseEntity.BUSINESS_ZONE);

        for (Guest guest : targets) {
            String rsvpUrl = guestMapper.buildRsvpUrl(guest.getRsvpToken());
            String whatsappUrl = guestMapper.buildWhatsAppUrl(guest, event);
            String recipient = resolveRecipient(guest, request.channel());

            if (recipient == null || recipient.isBlank()) {
                failed++;
                failures.add(new ReminderFailure(
                        guest.getId(),
                        guest.getFullName(),
                        rsvpUrl,
                        whatsappUrl,
                        "Missing contact details for " + request.channel()
                ));
                continue;
            }

            NotificationRequest notifReq = buildInvitationNotification(
                    event, guest, request.channel(), recipient, rsvpUrl, icsAttachment);
            NotificationResult result = notificationDispatcher.dispatch(request.channel(), notifReq);

            if (result.isSent()) {
                sent++;
                guest.setLastReminderAt(now);
                guestRepository.save(guest);
            } else {
                failed++;
                failures.add(new ReminderFailure(
                        guest.getId(),
                        guest.getFullName(),
                        rsvpUrl,
                        whatsappUrl,
                        result.reason() != null ? result.reason() : "Delivery failed"
                ));
            }
        }

        return new RemindGuestsResponse(sent, failed, failures);
    }

    @Override
    @Transactional(readOnly = true)
    public PublicRsvpDetailsResponse getPublicRsvp(String token) {
        Guest guest = guestRepository.findByRsvpToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("This invitation link is not valid"));
        return guestMapper.toPublicDetails(guest);
    }

    @Override
    public PublicRsvpSubmitResponse submitPublicRsvp(String token, RsvpSubmitRequest request) {
        Guest guest = guestRepository.findByRsvpToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("This invitation link is not valid"));

        if (guest.getEvent().getStatus() == EventStatus.COMPLETED) {
            throw new EventCompletedRsvpException("This event has already taken place. RSVPs are closed.");
        }

        applyResponse(guest, request);
        guestRepository.save(guest);
        log.info("Public RSVP submitted: guestId={} status={}", guest.getId(), guest.getStatus());
        return new PublicRsvpSubmitResponse(guest.getStatus(), "Thank you");
    }

    private void applyResponse(Guest guest, RsvpSubmitRequest request) {
        if (request.status() == RsvpStatus.PENDING) {
            throw new BusinessValidationException("status", "Please select Attending, Declined, or Maybe");
        }
        try {
            guest.respond(request.status(), request.partySize(), request.message());
        } catch (IllegalArgumentException ex) {
            throw new BusinessValidationException("partySize", ex.getMessage());
        }
    }

    private String resolveRecipient(Guest guest, Channel channel) {
        return switch (channel) {
            case EMAIL -> guest.getEmail();
            case SMS, WHATSAPP -> guest.getPhone();
        };
    }

    private NotificationRequest buildInvitationNotification(
            Event event,
            Guest guest,
            Channel channel,
            String recipient,
            String rsvpUrl,
            byte[] icsAttachment) {

        String body = String.format(
                "Karibu %s! Umealikwa kwenye %s (%s%s). Thibitisha ushiriki wako: %s",
                guest.getFullName(),
                event.getTitle(),
                event.getEventDate(),
                event.getLocation() != null ? ", " + event.getLocation() : "",
                rsvpUrl
        );

        String subject = channel == Channel.EMAIL ? "Invitation: " + event.getTitle() : null;
        boolean html = channel == Channel.EMAIL;
        if (html) {
            body = buildEmailInvitationBody(guest, event, rsvpUrl);
        }
        return new NotificationRequest(
                event.getId(),
                guest.getId(),
                channel,
                recipient,
                subject,
                body,
                html,
                guest.getFullName(),
                event.getTitle(),
                rsvpUrl,
                icsAttachment
        );
    }

    private String buildEmailInvitationBody(Guest guest, Event event, String rsvpUrl) {
        return """
                <!doctype html>
                <html><body style="margin:0;padding:28px;background:#f6f8f7;font-family:Arial,sans-serif;color:#212529">
                  <main style="max-width:560px;margin:auto;padding:32px;background:#fff;border:1px solid #d4ddd8;border-radius:16px">
                    <p style="margin:0 0 8px;color:#d7ae54;font-size:12px;font-weight:bold;letter-spacing:1.5px">YOU'RE INVITED</p>
                    <h1 style="margin:0 0 18px;color:#1d234e;font-size:26px">%s</h1>
                    <p>Hello %s,</p>
                    <p>You are invited to <strong>%s</strong> on <strong>%s</strong>%s.</p>
                    <p>Please use the button below to confirm whether you can attend. The page also lets you send a note or feedback to the host.</p>
                    <p style="margin:28px 0;text-align:center"><a href="%s" style="display:inline-block;padding:14px 24px;border-radius:9px;background:#176953;color:#fff;text-decoration:none;font-weight:bold">Confirm your RSVP</a></p>
                    <p style="font-size:13px;color:#6c757d">If the button does not open, copy this link into your browser:<br><a href="%s" style="color:#176953;word-break:break-all">%s</a></p>
                    <p style="margin:24px 0 0;color:#777;font-size:12px">EventPlanner — Tanzania</p>
                  </main>
                </body></html>
                """.formatted(
                HtmlUtils.htmlEscape(event.getTitle()),
                HtmlUtils.htmlEscape(guest.getFullName()),
                HtmlUtils.htmlEscape(event.getTitle()),
                HtmlUtils.htmlEscape(event.getEventDate().toString()),
                event.getLocation() == null || event.getLocation().isBlank()
                        ? "" : " at <strong>" + HtmlUtils.htmlEscape(event.getLocation()) + "</strong>",
                HtmlUtils.htmlEscape(rsvpUrl),
                HtmlUtils.htmlEscape(rsvpUrl),
                HtmlUtils.htmlEscape(rsvpUrl)
        );
    }
}
