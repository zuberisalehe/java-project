package com.eventplanner.admin.controller;

import com.eventplanner.admin.dto.AdminEnabledRequest;
import com.eventplanner.admin.dto.AdminStatsResponse;
import com.eventplanner.admin.dto.AdminUserResponse;
import com.eventplanner.admin.service.AdminService;
import com.eventplanner.auth.service.CurrentUserService;
import com.eventplanner.shared.dto.PageResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Role-protected administrative REST endpoints.
 */
@RestController
@RequestMapping("/api/admin")
public class AdminApiController {

    private final AdminService adminService;
    private final CurrentUserService currentUserService;

    public AdminApiController(AdminService adminService, CurrentUserService currentUserService) {
        this.adminService = adminService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/users")
    public PageResponse<AdminUserResponse> listUsers(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        return adminService.listUsers(q, pageable);
    }

    @PatchMapping("/users/{id}")
    public AdminUserResponse setEnabled(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody AdminEnabledRequest request) {
        return adminService.setUserEnabled(id, request.enabled(),
                currentUserService.requireUserId(authentication));
    }

    @DeleteMapping("/users/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(Authentication authentication, @PathVariable Long id) {
        adminService.deleteUser(id, currentUserService.requireUserId(authentication));
    }

    @GetMapping("/stats")
    public AdminStatsResponse stats() {
        return adminService.getStats();
    }
}
