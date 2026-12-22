package com.eventplanner.auth.dto;

/**
 * Simple informational message response envelope.
 *
 * @param message status or confirmation message
 */
public record MessageResponse(String message) {
}
