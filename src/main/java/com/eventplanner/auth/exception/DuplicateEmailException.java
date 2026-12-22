package com.eventplanner.auth.exception;

/**
 * Thrown when attempting to register with an email address already in use.
 */
public class DuplicateEmailException extends RuntimeException {

    /**
     * Constructs a new {@code DuplicateEmailException}.
     *
     * @param message descriptive conflict message
     */
    public DuplicateEmailException(String message) {
        super(message);
    }
}
