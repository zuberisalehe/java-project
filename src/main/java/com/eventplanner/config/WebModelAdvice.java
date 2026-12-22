package com.eventplanner.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Supplies common navigation attributes to Thymeleaf views without exposing raw servlet
 * request objects inside templates (Spring Boot 3 / Thymeleaf 3.1+ compliant).
 */
@ControllerAdvice(annotations = Controller.class)
public class WebModelAdvice {

    /**
     * Exposes the current request URI path for active navbar highlighting.
     *
     * @param request incoming HTTP request
     * @return request URI path
     */
    @ModelAttribute("currentPath")
    public String currentPath(HttpServletRequest request) {
        return request != null ? request.getRequestURI() : "/";
    }
}
