package com.eventplanner.auth.dto;

import com.eventplanner.auth.entity.Role;

/**
 * Safe public user representation exposed in authentication responses.
 *
 * @param id       user identifier
 * @param fullName full display name
 * @param email    user email
 * @param role     assigned security role
 */
public record UserResponse(
        Long id,
        String fullName,
        String email,
        Role role
) {
}
