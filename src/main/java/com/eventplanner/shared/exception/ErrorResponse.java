package com.eventplanner.shared.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/**
 * Standard REST API error envelope returned by {@code GlobalExceptionHandler}.
 *
 * @param timestamp time the error occurred in the business time zone
 * @param status    HTTP status code
 * @param code      application-specific error code
 * @param message   user-friendly error summary
 * @param path      request URI path
 * @param errors    optional field validation errors
 * @param details   optional structured metadata (for example budget overflow figures)
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        OffsetDateTime timestamp,
        int status,
        String code,
        String message,
        String path,
        List<FieldValidationError> errors,
        Map<String, Object> details
) {
}
