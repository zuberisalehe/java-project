package com.eventplanner.auth.service;

import com.eventplanner.auth.dto.*;

/**
 * Business-logic interface for user registration, authentication, and password management.
 */
public interface AuthService {

    /**
     * Registers a new user account.
     *
     * @param request validated registration payload
     * @return created user summary
     * @throws com.eventplanner.auth.exception.DuplicateEmailException if email already registered
     */
    UserResponse register(RegisterRequest request);

    /**
     * Authenticates credentials and returns a signed JWT.
     *
     * @param request validated login payload
     * @return JWT auth response
     */
    AuthResponse login(LoginRequest request);

    /**
     * Initiates a password reset flow. Sends a single-use reset email.
     * Always returns without error regardless of whether the email exists (non-enumerating).
     *
     * @param request email payload
     */
    void forgotPassword(ForgotPasswordRequest request);

    /**
     * Completes a password reset using the plaintext token from the reset email.
     *
     * @param request token and new password payload
     * @throws com.eventplanner.auth.exception.InvalidTokenException if token is invalid or expired
     */
    void resetPassword(ResetPasswordRequest request);
}
