package com.eventplanner.auth.controller;

import com.eventplanner.auth.dto.*;
import com.eventplanner.auth.exception.DuplicateEmailException;
import com.eventplanner.auth.exception.InvalidTokenException;
import com.eventplanner.auth.service.AuthService;
import com.eventplanner.shared.exception.BusinessValidationException;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Thymeleaf web controller for user authentication flows: register, login, forgot/reset password.
 * No business logic — delegates entirely to {@link AuthService}.
 */
@Controller
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    // ─── Landing ──────────────────────────────────────────────────────────────

    /**
     * Renders the public landing page.
     *
     * @return landing view
     */
    @GetMapping("/")
    public String landing() {
        return "landing";
    }

    // ─── Login ────────────────────────────────────────────────────────────────

    /**
     * Renders the login form.
     *
     * @param error    present if credentials failed
     * @param logout   present if user just logged out
     * @param rateLimited present if rate limit was triggered
     * @param model    Spring MVC model
     * @return login view
     */
    @GetMapping("/login")
    public String loginPage(
            @RequestParam(required = false) String error,
            @RequestParam(required = false) String logout,
            @RequestParam(required = false) String rateLimited,
            Model model) {
        if (error != null) model.addAttribute("loginError", "Invalid email or password.");
        if (logout != null) model.addAttribute("logoutMessage", "You have been signed out.");
        if (rateLimited != null) model.addAttribute("rateLimitedMessage",
                "Too many attempts. Please try again in a minute.");
        return "auth/login";
    }

    // ─── Register ─────────────────────────────────────────────────────────────

    /**
     * Renders the registration form.
     *
     * @param model Spring MVC model
     * @return register view
     */
    @GetMapping("/register")
    public String registerPage(Model model) {
        if (!model.containsAttribute("registerForm")) {
            model.addAttribute("registerForm", new RegisterForm());
        }
        return "auth/register";
    }

    /**
     * Processes the registration form submission.
     *
     * @param form            bound and validated registration form
     * @param bindingResult   validation errors
     * @param redirectAttributes flash attributes for redirect
     * @return redirect to login on success, or back to register on error
     */
    @PostMapping("/register")
    public String register(
            @Valid @ModelAttribute("registerForm") RegisterForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return "auth/register";
        }

        if (!form.getPassword().equals(form.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "mismatch",
                    "Passwords do not match.");
            return "auth/register";
        }

        try {
            authService.register(form.toRequest());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Account created! Please sign in.");
            return "redirect:/login";
        } catch (DuplicateEmailException ex) {
            bindingResult.rejectValue("email", "duplicate", ex.getMessage());
            return "auth/register";
        } catch (BusinessValidationException ex) {
            bindingResult.rejectValue(ex.getField(), "invalid", ex.getMessage());
            return "auth/register";
        }
    }

    // ─── Forgot Password ──────────────────────────────────────────────────────

    /**
     * Renders the forgot-password request form.
     *
     * @return forgot-password view
     */
    @GetMapping("/forgot-password")
    public String forgotPasswordPage() {
        return "auth/forgot-password";
    }

    /**
     * Processes the forgot-password email submission.
     *
     * @param email               submitted email address
     * @param redirectAttributes  flash attributes
     * @return redirect back to form with neutral message (no enumeration)
     */
    @PostMapping("/forgot-password")
    public String forgotPassword(
            @RequestParam String email,
            RedirectAttributes redirectAttributes) {

        // Always show the same message regardless of whether email exists (AUTH-04)
        try {
            authService.forgotPassword(new ForgotPasswordRequest(email));
        } catch (Exception ignored) {
            // suppress all exceptions to prevent user enumeration
        }

        redirectAttributes.addFlashAttribute("successMessage",
                "If that email is registered, you will receive a reset link shortly.");
        return "redirect:/forgot-password";
    }

    // ─── Reset Password ───────────────────────────────────────────────────────

    /**
     * Renders the password reset form pre-populated with the token from the URL.
     *
     * @param token token from the reset link
     * @param model Spring MVC model
     * @return reset-password view
     */
    @GetMapping("/reset-password")
    public String resetPasswordPage(
            @RequestParam(required = false) String token,
            Model model) {

        if (token == null || token.isBlank()) {
            model.addAttribute("tokenError",
                    "No reset token provided. Please use the link from your email.");
            return "auth/reset-password";
        }

        if (!model.containsAttribute("resetForm")) {
            ResetPasswordForm form = new ResetPasswordForm();
            form.setToken(token);
            model.addAttribute("resetForm", form);
        }
        return "auth/reset-password";
    }

    /**
     * Processes the password reset form submission.
     *
     * @param form              bound and validated reset form
     * @param bindingResult     validation errors
     * @param redirectAttributes flash attributes
     * @return redirect to login on success, or back to form on error
     */
    @PostMapping("/reset-password")
    public String resetPassword(
            @Valid @ModelAttribute("resetForm") ResetPasswordForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return "auth/reset-password";
        }

        if (!form.getNewPassword().equals(form.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "mismatch",
                    "Passwords do not match.");
            return "auth/reset-password";
        }

        try {
            authService.resetPassword(form.toRequest());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Password reset successfully. Please sign in with your new password.");
            return "redirect:/login";
        } catch (InvalidTokenException ex) {
            redirectAttributes.addFlashAttribute("tokenError", ex.getMessage());
            return "redirect:/forgot-password";
        }
    }
}
