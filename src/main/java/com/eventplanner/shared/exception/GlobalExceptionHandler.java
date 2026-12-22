package com.eventplanner.shared.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

/**
 * Global REST exception handler producing standardised {@link ErrorResponse} envelopes
 * for all {@code @RestController} endpoints. Thymeleaf error pages are handled separately.
 */
@RestControllerAdvice(annotations = RestController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Africa/Dar_es_Salaam");

    // ─── 400 Validation ───────────────────────────────────────────────────────

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpServletRequest request) {

        List<FieldValidationError> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> new FieldValidationError(fe.getField(), fe.getDefaultMessage()))
                .toList();

        return ResponseEntity.badRequest().body(errorResponse(
                HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                "Validation failed", request.getRequestURI(), errors, null));
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<ErrorResponse> handleBindException(
            BindException ex, HttpServletRequest request) {

        List<FieldValidationError> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> new FieldValidationError(fe.getField(), fe.getDefaultMessage()))
                .toList();

        return ResponseEntity.badRequest().body(errorResponse(
                HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                "Validation failed", request.getRequestURI(), errors, null));
    }

    @ExceptionHandler(BusinessValidationException.class)
    public ResponseEntity<ErrorResponse> handleBusinessValidation(
            BusinessValidationException ex, HttpServletRequest request) {

        List<FieldValidationError> errors = ex.getField() != null
                ? List.of(new FieldValidationError(ex.getField(), ex.getMessage()))
                : List.of();

        return ResponseEntity.badRequest().body(errorResponse(
                HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                ex.getMessage(), request.getRequestURI(), errors, null));
    }

    // ─── 404 Not Found ────────────────────────────────────────────────────────

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(
            ResourceNotFoundException ex, HttpServletRequest request) {

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorResponse(
                HttpStatus.NOT_FOUND, "NOT_FOUND",
                ex.getMessage(), request.getRequestURI(), null, null));
    }

    // ─── 409 Conflict ─────────────────────────────────────────────────────────

    @ExceptionHandler(com.eventplanner.auth.exception.DuplicateEmailException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateEmail(
            com.eventplanner.auth.exception.DuplicateEmailException ex,
            HttpServletRequest request) {

        return ResponseEntity.status(HttpStatus.CONFLICT).body(errorResponse(
                HttpStatus.CONFLICT, "DUPLICATE_EMAIL",
                ex.getMessage(), request.getRequestURI(), null, null));
    }

    @ExceptionHandler(com.eventplanner.budget.exception.BudgetExceededException.class)
    public ResponseEntity<ErrorResponse> handleBudgetExceeded(
            com.eventplanner.budget.exception.BudgetExceededException ex,
            HttpServletRequest request) {

        Map<String, Object> details = Map.of(
                "totalBudget", ex.getTotalBudget(),
                "totalSpentAfter", ex.getTotalSpentAfter(),
                "exceedsBy", ex.getExceedsBy()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(errorResponse(
                HttpStatus.CONFLICT, "BUDGET_EXCEEDED",
                ex.getMessage(), request.getRequestURI(), null, details));
    }

    @ExceptionHandler(com.eventplanner.guest.exception.DuplicateGuestPhoneException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateGuestPhone(
            com.eventplanner.guest.exception.DuplicateGuestPhoneException ex,
            HttpServletRequest request) {

        return ResponseEntity.status(HttpStatus.CONFLICT).body(errorResponse(
                HttpStatus.CONFLICT, "DUPLICATE_PHONE",
                ex.getMessage(), request.getRequestURI(), null, null));
    }

    @ExceptionHandler(com.eventplanner.guest.exception.EventCompletedRsvpException.class)
    public ResponseEntity<ErrorResponse> handleCompletedRsvp(
            com.eventplanner.guest.exception.EventCompletedRsvpException ex,
            HttpServletRequest request) {

        return ResponseEntity.status(HttpStatus.CONFLICT).body(errorResponse(
                HttpStatus.CONFLICT, "EVENT_COMPLETED",
                ex.getMessage(), request.getRequestURI(), null, null));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleMaxUploadSize(
            MaxUploadSizeExceededException ex,
            HttpServletRequest request) {

        return ResponseEntity.badRequest().body(errorResponse(
                HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                "Uploaded file exceeds the maximum allowed size of 2 MB.",
                request.getRequestURI(), null, null));
    }

    // ─── 400 Invalid Token ────────────────────────────────────────────────────

    @ExceptionHandler(com.eventplanner.auth.exception.InvalidTokenException.class)
    public ResponseEntity<ErrorResponse> handleInvalidToken(
            com.eventplanner.auth.exception.InvalidTokenException ex,
            HttpServletRequest request) {

        return ResponseEntity.badRequest().body(errorResponse(
                HttpStatus.BAD_REQUEST, "INVALID_TOKEN",
                ex.getMessage(), request.getRequestURI(), null, null));
    }

    // ─── 401/403 Security ─────────────────────────────────────────────────────

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthException(
            AuthenticationException ex, HttpServletRequest request) {

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errorResponse(
                HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED",
                "Authentication required", request.getRequestURI(), null, null));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(
            AccessDeniedException ex, HttpServletRequest request) {

        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(errorResponse(
                HttpStatus.FORBIDDEN, "FORBIDDEN",
                "Access denied", request.getRequestURI(), null, null));
    }

    // ─── 500 Internal ─────────────────────────────────────────────────────────

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneral(
            Exception ex, HttpServletRequest request) {

        log.error("Unhandled exception at {}: {}", request.getRequestURI(), ex.getMessage(), ex);

        return ResponseEntity.internalServerError().body(errorResponse(
                HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "An unexpected error occurred. Please try again later.",
                request.getRequestURI(), null, null));
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private ErrorResponse errorResponse(
            HttpStatus status, String code, String message,
            String path, List<FieldValidationError> errors,
            Map<String, Object> details) {

        return new ErrorResponse(
                OffsetDateTime.now(BUSINESS_ZONE),
                status.value(), code, message, path, errors, details);
    }
}
