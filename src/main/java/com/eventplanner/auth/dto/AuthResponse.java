package com.eventplanner.auth.dto;

/**
 * JWT login response returned by {@code /api/auth/login}.
 *
 * @param accessToken signed JWT access token
 * @param tokenType   token scheme ({@code Bearer})
 * @param expiresIn   token validity duration in seconds
 * @param user        authenticated user summary
 */
public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        UserResponse user
) {
}
