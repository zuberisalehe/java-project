package com.eventplanner.shared.exception;

/**
 * Thrown when a requested domain resource does not exist or is not owned
 * by the authenticated user (enforcing 404 isolation to avoid existence leaks).
 */
public class ResourceNotFoundException extends RuntimeException {

    /**
     * Constructs a new {@code ResourceNotFoundException} with a descriptive message.
     *
     * @param message human-readable error message
     */
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
