package com.eventplanner.guest.exception;

/**
 * Thrown when adding or updating a guest with a phone number already registered for the same event.
 */
public class DuplicateGuestPhoneException extends RuntimeException {

    /**
     * Constructs a new {@code DuplicateGuestPhoneException}.
     *
     * @param message descriptive conflict message
     */
    public DuplicateGuestPhoneException(String message) {
        super(message);
    }
}
