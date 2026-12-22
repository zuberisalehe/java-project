package com.eventplanner.guest.entity;

import com.eventplanner.event.entity.Event;
import com.eventplanner.shared.entity.BaseEntity;
import com.eventplanner.shared.util.TokenUtil;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Invited guest for an {@link Event}, holding an unguessable UUID v4 RSVP token.
 */
@Entity
@Table(name = "guests")
public class Guest extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(length = 20)
    private String phone;

    @Column(length = 150)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RsvpStatus status = RsvpStatus.PENDING;

    @Column(name = "party_size", nullable = false)
    private int partySize = 1;

    @Column(name = "rsvp_token", nullable = false, unique = true, updatable = false, length = 36, columnDefinition = "CHAR(36)")
    private String rsvpToken;

    @Column(name = "rsvp_message", length = 500)
    private String rsvpMessage;

    @Column(name = "responded_at")
    private LocalDateTime respondedAt;

    @Column(name = "last_reminder_at")
    private LocalDateTime lastReminderAt;

    public Event getEvent() { return event; }
    public void setEvent(Event event) { this.event = event; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public RsvpStatus getStatus() { return status; }
    public void setStatus(RsvpStatus status) { this.status = status; }

    public int getPartySize() { return partySize; }
    public void setPartySize(int partySize) { this.partySize = partySize; }

    public String getRsvpToken() { return rsvpToken; }
    public void setRsvpToken(String rsvpToken) { this.rsvpToken = rsvpToken; }

    public String getRsvpMessage() { return rsvpMessage; }
    public void setRsvpMessage(String rsvpMessage) { this.rsvpMessage = rsvpMessage; }

    public LocalDateTime getRespondedAt() { return respondedAt; }
    public void setRespondedAt(LocalDateTime respondedAt) { this.respondedAt = respondedAt; }

    public LocalDateTime getLastReminderAt() { return lastReminderAt; }
    public void setLastReminderAt(LocalDateTime lastReminderAt) { this.lastReminderAt = lastReminderAt; }

    /** Ensures a UUID v4 RSVP token is generated before initial persistence. */
    @PrePersist
    protected void generateToken() {
        super.onCreate();
        if (this.rsvpToken == null || this.rsvpToken.isBlank()) {
            this.rsvpToken = TokenUtil.generateUuidToken();
        }
    }

    /**
     * Records or updates this guest's RSVP response while enforcing domain invariants.
     *
     * @param newStatus non-PENDING RSVP choice
     * @param size      optional party size applied when {@code ATTENDING}
     * @param message   optional note to the event host
     */
    public void respond(RsvpStatus newStatus, Integer size, String message) {
        if (newStatus == null || newStatus == RsvpStatus.PENDING) {
            throw new IllegalArgumentException("Cannot respond with PENDING status");
        }
        if (size != null && (size < 1 || size > 20)) {
            throw new IllegalArgumentException("Party size must be between 1 and 20");
        }
        this.status = newStatus;
        if (newStatus == RsvpStatus.ATTENDING && size != null) {
            this.partySize = size;
        }
        this.rsvpMessage = (message != null && !message.isBlank()) ? message.trim() : null;
        this.respondedAt = LocalDateTime.now(BUSINESS_ZONE);
    }
}
