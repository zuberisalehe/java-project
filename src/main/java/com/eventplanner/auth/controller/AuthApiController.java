package com.eventplanner.auth.controller;

import com.eventplanner.auth.dto.*;
import com.eventplanner.auth.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

/**
 * REST API controller for authentication operations (register, login, password management).
 * Stateless — no session, no CSRF. Secured by {@link com.eventplanner.config.SecurityConfig}'s
 * API filter chain.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthApiController {

    private final AuthService authService;

    public AuthApiController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * Registers a new user account.
     *
     * @param request validated registration payload
     * @return 201 Created with user summary and Location header
     */
    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        UserResponse user = authService.register(request);
        return ResponseEntity
                .created(URI.create("/api/users/" + user.id()))
                .body(user);
    }

    /**
     * Authenticates credentials and returns a JWT access token.
     *
     * @param request login credentials
     * @return 200 OK with JWT token and user info
     */
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    /**
     * Invalidates the JWT on the client side (client must discard the token).
     * Returns 204 No Content.
     *
     * @return 204 No Content
     */
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout() {
        // JWT is stateless; the client is responsible for discarding the token.
        // A deny-list can be added in a future iteration.
    }

    /**
     * Initiates a password reset flow. Always returns the same response to prevent user enumeration.
     *
     * @param request email payload
     * @return 202 Accepted with neutral message
     */
    @PostMapping("/forgot-password")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public MessageResponse forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request);
        return new MessageResponse(
                "If that email is registered, a password reset link has been sent."
        );
    }

    /**
     * Completes a password reset using the single-use token from the email.
     *
     * @param request token and new password
     * @return 200 OK with confirmation message
     */
    @PostMapping("/reset-password")
    public ResponseEntity<MessageResponse> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ResponseEntity.ok(new MessageResponse("Your password has been reset successfully."));
    }
}
