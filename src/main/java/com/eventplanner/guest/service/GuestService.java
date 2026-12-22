package com.eventplanner.guest.service;

import com.eventplanner.guest.dto.CsvImportResultResponse;
import com.eventplanner.guest.dto.GuestRequest;
import com.eventplanner.guest.dto.GuestResponse;
import com.eventplanner.guest.dto.GuestStatsResponse;
import com.eventplanner.guest.dto.PublicRsvpDetailsResponse;
import com.eventplanner.guest.dto.PublicRsvpSubmitResponse;
import com.eventplanner.guest.dto.RemindGuestsRequest;
import com.eventplanner.guest.dto.RemindGuestsResponse;
import com.eventplanner.guest.dto.RsvpSubmitRequest;
import com.eventplanner.guest.entity.RsvpStatus;
import com.eventplanner.shared.dto.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

/**
 * Business-logic service for guest list management, CSV bulk imports,
 * invitation reminders, and public no-login RSVP responses.
 */
public interface GuestService {

    /**
     * Lists guests for an owned event with search, status filtering, and pagination.
     */
    PageResponse<GuestResponse> listGuests(
            Long eventId,
            Long userId,
            String keyword,
            RsvpStatus status,
            Pageable pageable
    );

    /**
     * Computes guest RSVP counts, attending headcount, and response rate percentage.
     */
    GuestStatsResponse getStats(Long eventId, Long userId);

    /**
     * Adds a single guest to an owned event, normalizing phone and checking duplicates.
     */
    GuestResponse addGuest(Long eventId, Long userId, GuestRequest request);

    /**
     * Updates an existing guest owned by the user.
     */
    GuestResponse updateGuest(Long guestId, Long userId, GuestRequest request);

    /**
     * Deletes a guest owned by the user.
     */
    void deleteGuest(Long guestId, Long userId);

    /**
     * Allows the organizer to record or adjust a guest's RSVP response manually.
     */
    GuestResponse recordManualRsvp(Long guestId, Long userId, RsvpSubmitRequest request);

    /**
     * Imports guests from a UTF-8 CSV file (max 2 MB / 1,000 rows), skipping duplicate phones.
     */
    CsvImportResultResponse importCsv(Long eventId, Long userId, MultipartFile file);

    /**
     * Sends invitations or reminders to selected guests or all {@code PENDING}/{@code MAYBE} guests.
     */
    RemindGuestsResponse remindGuests(Long eventId, Long userId, RemindGuestsRequest request);

    /**
     * Loads public invitation details by unique UUID v4 RSVP token (no authentication required).
     */
    PublicRsvpDetailsResponse getPublicRsvp(String token);

    /**
     * Records or updates a guest's RSVP response via their personal UUID v4 token.
     */
    PublicRsvpSubmitResponse submitPublicRsvp(String token, RsvpSubmitRequest request);
}
