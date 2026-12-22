package com.eventplanner.admin.service;

import com.eventplanner.admin.dto.AdminStatsResponse;
import com.eventplanner.admin.dto.AdminUserResponse;
import com.eventplanner.shared.dto.PageResponse;
import org.springframework.data.domain.Pageable;

public interface AdminService {

    /**
     * Searches or lists platform users as a paginated safe projection.
     */
    PageResponse<AdminUserResponse> listUsers(String keyword, Pageable pageable);

    /**
     * Enables or disables a user while preventing administrator lockout.
     */
    AdminUserResponse setUserEnabled(Long userId, boolean enabled, Long actingUserId);

    /**
     * Deletes a user and their owned data, while preventing self-deletion and administrator lockout.
     */
    void deleteUser(Long userId, Long actingUserId);

    /**
     * Returns platform-wide user, event, guest, RSVP, and notification counts.
     */
    AdminStatsResponse getStats();
}
