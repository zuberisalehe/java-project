package com.eventplanner.admin.dto;

import com.eventplanner.auth.entity.Role;

import java.time.LocalDateTime;

/**
 * Administrative user projection that excludes credential and reset-token data.
 */
public record AdminUserResponse(
        Long id,
        String fullName,
        String email,
        Role role,
        boolean enabled,
        LocalDateTime createdAt
) {
}
