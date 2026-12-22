package com.eventplanner.guest.mapper;

import com.eventplanner.config.AppProperties;
import com.eventplanner.event.entity.Event;
import com.eventplanner.event.entity.EventStatus;
import com.eventplanner.guest.dto.GuestRequest;
import com.eventplanner.guest.dto.GuestResponse;
import com.eventplanner.guest.dto.PublicRsvpDetailsResponse;
import com.eventplanner.guest.entity.Guest;
import com.eventplanner.guest.entity.RsvpStatus;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Mapper converting {@link Guest} entities into organizer and public RSVP DTOs.
 */
@Component
public class GuestMapper {

    private final AppProperties appProperties;

    public GuestMapper(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    /**
     * Creates a new {@link Guest} entity with {@code PENDING} default status.
     *
     * @param request         validated guest payload
     * @param normalizedPhone E.164 phone or {@code null}
     * @param event           parent event
     * @return unpersisted {@link Guest}
     */
    public Guest toEntity(GuestRequest request, String normalizedPhone, Event event) {
        Guest guest = new Guest();
        guest.setEvent(event);
        guest.setStatus(RsvpStatus.PENDING);
        applyBasicFields(guest, request, normalizedPhone);
        return guest;
    }

    /**
     * Updates mutable guest contact fields without altering RSVP token or response status.
     *
     * @param guest           managed guest entity
     * @param request         validated guest payload
     * @param normalizedPhone E.164 phone or {@code null}
     */
    public void updateEntity(Guest guest, GuestRequest request, String normalizedPhone) {
        applyBasicFields(guest, request, normalizedPhone);
    }

    /**
     * Builds the personal shareable RSVP URL for a guest token.
     *
     * @param rsvpToken UUID v4 RSVP token
     * @return absolute RSVP URL
     */
    public String buildRsvpUrl(String rsvpToken) {
        String base = appProperties.getBaseUrl();
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + "/rsvp/" + rsvpToken;
    }

    /**
     * Builds a zero-cost WhatsApp click-to-chat URL prefilled with a Swahili/English invitation.
     *
     * @param guest guest entity
     * @param event parent event
     * @return {@code https://wa.me/...} URL, or {@code null} if phone is absent
     */
    public String buildWhatsAppUrl(Guest guest, Event event) {
        if (guest.getPhone() == null || guest.getPhone().isBlank()) {
            return null;
        }
        String rsvpUrl = buildRsvpUrl(guest.getRsvpToken());
        String msg = String.format(
                "Karibu %s! Umealikwa kwenye %s (%s). Thibitisha ushiriki wako hapa: %s",
                guest.getFullName(),
                event.getTitle(),
                event.getEventDate(),
                rsvpUrl
        );
        String digits = guest.getPhone().replace("+", "");
        return "https://wa.me/" + digits + "?text=" + URLEncoder.encode(msg, StandardCharsets.UTF_8);
    }

    /**
     * Maps a {@link Guest} to an organizer-facing {@link GuestResponse}.
     *
     * @param guest persisted guest
     * @return guest DTO
     */
    public GuestResponse toResponse(Guest guest) {
        return new GuestResponse(
                guest.getId(),
                guest.getFullName(),
                guest.getPhone(),
                guest.getEmail(),
                guest.getStatus(),
                guest.getPartySize(),
                guest.getRsvpToken(),
                buildRsvpUrl(guest.getRsvpToken()),
                buildWhatsAppUrl(guest, guest.getEvent()),
                guest.getRsvpMessage(),
                guest.getRespondedAt(),
                guest.getLastReminderAt()
        );
    }

    /**
     * Maps a {@link Guest} and parent {@link Event} to a safe public RSVP DTO.
     *
     * @param guest persisted guest with event loaded
     * @return public RSVP details DTO
     */
    public PublicRsvpDetailsResponse toPublicDetails(Guest guest) {
        Event event = guest.getEvent();
        return new PublicRsvpDetailsResponse(
                guest.getFullName(),
                guest.getStatus(),
                guest.getPartySize(),
                guest.getRsvpMessage(),
                event.getStatus() == EventStatus.COMPLETED,
                new PublicRsvpDetailsResponse.PublicEventInfo(
                        event.getTitle(),
                        event.getType(),
                        event.getEventDate(),
                        event.getEventTime(),
                        event.getLocation(),
                        event.getDescription()
                )
        );
    }

    private void applyBasicFields(Guest guest, GuestRequest request, String normalizedPhone) {
        guest.setFullName(request.fullName().trim());
        guest.setPhone(normalizedPhone);
        guest.setEmail(request.email() != null && !request.email().isBlank()
                ? request.email().trim().toLowerCase()
                : null);
        guest.setPartySize(request.partySize() != null ? request.partySize() : 1);
    }
}
