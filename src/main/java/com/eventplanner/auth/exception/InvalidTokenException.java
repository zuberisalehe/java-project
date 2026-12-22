package com.eventplanner.auth.exception;

/**
 * Thrown when a password reset token is invalid, expired, or has already been consumed.
 */
public class InvalidTokenException extends RuntimeException {

    /**
     * Constructs a new {@code InvalidTokenException}.
     *
     * @param message user-safe token error description
     */
    public InvalidTokenException(String message) {
        super(message);
    }
}
