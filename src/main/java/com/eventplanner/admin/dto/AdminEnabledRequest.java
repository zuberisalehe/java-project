package com.eventplanner.admin.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Request for changing a user's account availability.
 */
public record AdminEnabledRequest(@NotNull Boolean enabled) {
}
