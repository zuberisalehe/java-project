package com.eventplanner.guest.dto;

import com.eventplanner.guest.entity.RsvpStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Thymeleaf form-backing object for the public no-login RSVP submission page.
 */
public class PublicRsvpForm {

    @NotNull(message = "Please choose Attending, Declined, or Maybe")
    private RsvpStatus status;

    @Min(value = 1, message = "Party size must be at least 1")
    @Max(value = 20, message = "Party size must not exceed 20")
    private Integer partySize = 1;

    @Size(max = 500, message = "Message must not exceed 500 characters")
    private String message;

    public RsvpStatus getStatus() { return status; }
    public void setStatus(RsvpStatus status) { this.status = status; }

    public Integer getPartySize() { return partySize; }
    public void setPartySize(Integer partySize) { this.partySize = partySize; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    /**
     * Converts this form into an immutable {@link RsvpSubmitRequest}.
     *
     * @return API-compatible RSVP submit request
     */
    public RsvpSubmitRequest toRequest() {
        return new RsvpSubmitRequest(status, partySize, message);
    }
}
