package com.eventplanner.notification.dto;

import com.eventplanner.notification.entity.NotificationStatus;

/**
 * Non-throwing result returned by notification channel services.
 *
 * @param status delivery status ({@code SENT} or {@code FAILED})
 * @param reason optional failure explanation when {@code status == FAILED}
 */
public record NotificationResult(
        NotificationStatus status,
        String reason
) {
    /**
     * Creates a successful delivery result.
     *
     * @return {@code SENT} result
     */
    public static NotificationResult sent() {
        return new NotificationResult(NotificationStatus.SENT, null);
    }

    /**
     * Creates a failed delivery result with a user-safe reason.
     *
     * @param reason failure explanation
     * @return {@code FAILED} result
     */
    public static NotificationResult failed(String reason) {
        return new NotificationResult(NotificationStatus.FAILED, reason);
    }

    /**
     * Checks whether delivery succeeded.
     *
     * @return true if status is {@code SENT}
     */
    public boolean isSent() {
        return status == NotificationStatus.SENT;
    }
}
