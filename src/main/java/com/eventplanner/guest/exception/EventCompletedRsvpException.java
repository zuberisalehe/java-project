package com.eventplanner.guest.exception;

/**
 * Thrown when a guest attempts to submit or modify an RSVP after the event date has passed.
 */
public class EventCompletedRsvpException extends RuntimeException {

    /**
     * Constructs a new {@code EventCompletedRsvpException}.
     *
     * @param message human-readable explanation
     */
    public EventCompletedRsvpException(String message) {
        super(message);
    }
}
