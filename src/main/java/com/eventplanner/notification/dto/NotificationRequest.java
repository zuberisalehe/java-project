package com.eventplanner.notification.dto;

import com.eventplanner.notification.entity.Channel;

import java.util.Optional;

/**
 * Channel-agnostic payload passed to {@code NotificationService} and {@code NotificationDispatcher}.
 *
 * @param eventId    optional associated event ID for audit logging
 * @param guestId    optional associated guest ID for audit logging
 * @param channel    delivery channel
 * @param recipient  destination phone, email, or WhatsApp number
 * @param subject    optional subject line (used for email)
 * @param body       rendered message body
 * @param html       whether {@code body} contains HTML
 * @param guestName  optional guest display name for template-based channels
 * @param eventTitle optional event title for template-based channels
 * @param rsvpUrl    optional personal RSVP link
 * @param icsContent optional {@code .ics} calendar attachment bytes
 */
public record NotificationRequest(
        Long eventId,
        Long guestId,
        Channel channel,
        String recipient,
        String subject,
        String body,
        boolean html,
        String guestName,
        String eventTitle,
        String rsvpUrl,
        byte[] icsContent
) {
    /**
     * Returns optional calendar attachment bytes for email messages.
     *
     * @return optional ICS byte array
     */
    public Optional<byte[]> attachment() {
        return Optional.ofNullable(icsContent);
    }

    /**
     * Convenience factory for simple transactional emails (such as password reset).
     *
     * @param recipient recipient email address
     * @param subject   email subject
     * @param body      email body
     * @param html      whether body is HTML
     * @return constructed {@link NotificationRequest}
     */
    public static NotificationRequest email(String recipient, String subject, String body, boolean html) {
        return new NotificationRequest(null, null, Channel.EMAIL, recipient, subject, body, html,
                null, null, null, null);
    }
}
