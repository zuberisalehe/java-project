package com.eventplanner.shared.exception;

import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

/**
 * Global web MVC exception handler rendering user-friendly Thymeleaf error pages
 * for HTML controllers (separate from REST API JSON error envelopes).
 */
@ControllerAdvice(annotations = Controller.class)
@Order(Ordered.LOWEST_PRECEDENCE)
public class WebExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(WebExceptionHandler.class);

    /**
     * Renders a 404 error page when a resource is missing or owned by another user.
     *
     * @param ex       not-found exception
     * @param model    MVC model
     * @param response HTTP response to set 404 status
     * @return error template name
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public String handleNotFound(ResourceNotFoundException ex, Model model, HttpServletResponse response) {
        response.setStatus(HttpStatus.NOT_FOUND.value());
        model.addAttribute("status", 404);
        model.addAttribute("error", "Not Found");
        model.addAttribute("message", ex.getMessage());
        return "error/error";
    }

    /**
     * Renders a 403 error page when access is denied.
     *
     * @param ex       access denied exception
     * @param model    MVC model
     * @param response HTTP response to set 403 status
     * @return error template name
     */
    @ExceptionHandler(AccessDeniedException.class)
    public String handleForbidden(AccessDeniedException ex, Model model, HttpServletResponse response) {
        response.setStatus(HttpStatus.FORBIDDEN.value());
        model.addAttribute("status", 403);
        model.addAttribute("error", "Access Denied");
        model.addAttribute("message", "You do not have permission to access this resource.");
        return "error/error";
    }

    /**
     * Renders a safe 500 error page without leaking internal stack traces.
     *
     * @param ex       unexpected exception
     * @param model    MVC model
     * @param response HTTP response to set 500 status
     * @return error template name
     */
    @ExceptionHandler(Exception.class)
    public String handleGeneral(Exception ex, Model model, HttpServletResponse response) {
        log.error("Unhandled web exception: {}", ex.getMessage(), ex);
        response.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
        model.addAttribute("status", 500);
        model.addAttribute("error", "Internal Server Error");
        model.addAttribute("message", "Something went wrong. Please try again.");
        return "error/error";
    }
}
