package com.eventplanner.shared.exception;

/**
 * Field-level validation error entry included in API error responses.
 *
 * @param field   name of the invalid request field
 * @param message validation error description
 */
public record FieldValidationError(String field, String message) {
}
