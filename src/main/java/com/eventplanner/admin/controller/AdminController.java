package com.eventplanner.admin.controller;

import com.eventplanner.admin.dto.AdminUserResponse;
import com.eventplanner.admin.service.AdminService;
import com.eventplanner.auth.service.CurrentUserService;
import com.eventplanner.shared.dto.PageResponse;
import com.eventplanner.shared.exception.BusinessValidationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Thymeleaf administration page for user accounts and system aggregates.
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final AdminService adminService;
    private final CurrentUserService currentUserService;

    public AdminController(AdminService adminService, CurrentUserService currentUserService) {
        this.adminService = adminService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public String dashboard(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            Model model) {
        PageResponse<AdminUserResponse> users = adminService.listUsers(
                q, PageRequest.of(Math.max(0, page), 20, Sort.by(Sort.Direction.DESC, "createdAt")));
        model.addAttribute("users", users);
        model.addAttribute("q", q);
        model.addAttribute("stats", adminService.getStats());
        return "admin/index";
    }

    @PostMapping("/users/{id}/enabled")
    public String setEnabled(
            Authentication authentication,
            @PathVariable Long id,
            @RequestParam boolean enabled,
            RedirectAttributes redirectAttributes) {
        try {
            adminService.setUserEnabled(id, enabled, currentUserService.requireUserId(authentication));
            redirectAttributes.addFlashAttribute("successMessage",
                    enabled ? "Account enabled." : "Account disabled.");
        } catch (BusinessValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin";
    }

    @PostMapping("/users/{id}/delete")
    public String deleteUser(
            Authentication authentication,
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        try {
            adminService.deleteUser(id, currentUserService.requireUserId(authentication));
            redirectAttributes.addFlashAttribute("successMessage", "User and their data deleted.");
        } catch (BusinessValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin";
    }
}
