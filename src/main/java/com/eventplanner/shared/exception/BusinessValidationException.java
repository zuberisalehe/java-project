package com.eventplanner.shared.exception;

/**
 * Thrown when a business validation rule fails for a specific request field.
 */
public class BusinessValidationException extends RuntimeException {

    private final String field;

    /**
     * Constructs a business validation error associated with a field name.
     *
     * @param field   the offending field name, or {@code null} for object-level errors
     * @param message human-readable validation failure reason
     */
    public BusinessValidationException(String field, String message) {
        super(message);
        this.field = field;
    }

    /** @return offending field name, or {@code null} */
    public String getField() {
        return field;
    }
}
