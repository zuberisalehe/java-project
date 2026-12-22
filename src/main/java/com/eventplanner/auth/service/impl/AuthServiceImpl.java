package com.eventplanner.auth.service.impl;

import com.eventplanner.auth.dto.*;
import com.eventplanner.auth.entity.PasswordResetToken;
import com.eventplanner.auth.entity.Role;
import com.eventplanner.auth.entity.User;
import com.eventplanner.auth.exception.DuplicateEmailException;
import com.eventplanner.auth.exception.InvalidTokenException;
import com.eventplanner.auth.mapper.UserMapper;
import com.eventplanner.auth.repository.PasswordResetTokenRepository;
import com.eventplanner.auth.repository.UserRepository;
import com.eventplanner.auth.security.JwtService;
import com.eventplanner.auth.service.AuthService;
import com.eventplanner.config.AppProperties;
import com.eventplanner.notification.dto.NotificationRequest;
import com.eventplanner.notification.entity.Channel;
import com.eventplanner.notification.service.NotificationDispatcher;
import com.eventplanner.shared.util.PhoneUtil;
import com.eventplanner.shared.util.TokenUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Concrete implementation of {@link AuthService} containing all authentication business rules.
 */
@Service
@Transactional
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);
    private static final int TOKEN_VALIDITY_MINUTES = 30;
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Africa/Dar_es_Salaam");

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService;
    private final UserMapper userMapper;
    private final NotificationDispatcher notificationDispatcher;
    private final AppProperties appProperties;

    public AuthServiceImpl(
            UserRepository userRepository,
            PasswordResetTokenRepository tokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuthenticationManager authenticationManager,
            UserDetailsService userDetailsService,
            UserMapper userMapper,
            NotificationDispatcher notificationDispatcher,
            AppProperties appProperties) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
        this.userDetailsService = userDetailsService;
        this.userMapper = userMapper;
        this.notificationDispatcher = notificationDispatcher;
        this.appProperties = appProperties;
    }

    // ─── Register ─────────────────────────────────────────────────────────────

    /**
     * {@inheritDoc}
     * Normalizes the optional phone to E.164 format before persisting.
     */
    @Override
    public UserResponse register(RegisterRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new DuplicateEmailException(
                    "An account with email '" + request.email() + "' already exists.");
        }

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(request.email().trim().toLowerCase());
        user.setPhone(PhoneUtil.normalizeNullable(request.phone()));
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.USER);
        user.setEnabled(true);

        User saved = userRepository.save(user);
        log.info("New user registered: id={} email={}", saved.getId(), saved.getEmail());
        return userMapper.toResponse(saved);
    }

    // ─── Login ────────────────────────────────────────────────────────────────

    /**
     * {@inheritDoc}
     * Delegates credential validation to Spring Security's {@link AuthenticationManager}.
     */
    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.email().trim().toLowerCase(),
                        request.password()
                )
        );

        UserDetails userDetails = userDetailsService.loadUserByUsername(
                request.email().trim().toLowerCase());
        String token = jwtService.generateToken(userDetails);

        User user = userRepository.findByEmailIgnoreCase(request.email())
                .orElseThrow();

        return new AuthResponse(
                token,
                "Bearer",
                jwtService.getExpirationSeconds(),
                userMapper.toResponse(user)
        );
    }

    // ─── Forgot Password ──────────────────────────────────────────────────────

    /**
     * {@inheritDoc}
     * Always responds with a neutral message to prevent user enumeration (PRD AUTH-04).
     * Sends reset email asynchronously so the HTTP response is not delayed.
     */
    @Override
    public void forgotPassword(ForgotPasswordRequest request) {
        String email = request.email().trim().toLowerCase();

        userRepository.findByEmailIgnoreCase(email).ifPresent(user -> {
            tokenRepository.deleteByUserId(user.getId());

            String rawToken = TokenUtil.generateSecureResetToken();
            String tokenHash = TokenUtil.sha256Hex(rawToken);

            PasswordResetToken prt = new PasswordResetToken();
            prt.setUser(user);
            prt.setTokenHash(tokenHash);
            prt.setExpiresAt(LocalDateTime.now(BUSINESS_ZONE).plusMinutes(TOKEN_VALIDITY_MINUTES));
            prt.setUsed(false);
            tokenRepository.save(prt);

            String resetUrl = appProperties.getBaseUrl() + "/reset-password?token=" + rawToken;
            String body = buildResetEmailBody(user.getFullName(), resetUrl);

            notificationDispatcher.dispatchAsync(Channel.EMAIL, NotificationRequest.email(
                    user.getEmail(),
                    "Reset your EventPlanner password",
                    body,
                    true
            ));

            log.info("Password reset token issued for userId={}", user.getId());
        });
    }

    // ─── Reset Password ───────────────────────────────────────────────────────

    /**
     * {@inheritDoc}
     * Marks the token as used and re-hashes the new password with BCrypt.
     */
    @Override
    public void resetPassword(ResetPasswordRequest request) {
        String tokenHash = TokenUtil.sha256Hex(request.token());
        LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);

        PasswordResetToken prt = tokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new InvalidTokenException(
                        "This password reset link is invalid or has expired."));

        if (!prt.isUsable(now)) {
            throw new InvalidTokenException(
                    "This password reset link has expired or has already been used.");
        }

        User user = prt.getUser();
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        prt.setUsed(true);
        tokenRepository.save(prt);

        log.info("Password successfully reset for userId={}", user.getId());
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private String buildResetEmailBody(String fullName, String resetUrl) {
        return """
                <!DOCTYPE html>
                <html>
                <body style="font-family:Inter,sans-serif;background:#F8F9FA;padding:24px">
                  <div style="max-width:480px;margin:auto;background:#fff;border-radius:12px;padding:32px;
                              box-shadow:0 2px 12px rgba(0,0,0,.08)">
                    <h2 style="color:#6C2BD9;font-family:Poppins,sans-serif">Reset your password</h2>
                    <p>Hello %s,</p>
                    <p>We received a request to reset your EventPlanner password.
                       Click the button below to choose a new one. This link is valid for 30 minutes.</p>
                    <p style="text-align:center;margin:32px 0">
                      <a href="%s"
                         style="background:#6C2BD9;color:#fff;padding:12px 28px;border-radius:8px;
                                text-decoration:none;font-weight:600">Reset Password</a>
                    </p>
                    <p style="color:#6C757D;font-size:14px">
                      If you did not request a password reset, you can ignore this email — your password
                      will remain unchanged.
                    </p>
                    <hr style="border:0;border-top:1px solid #EFE7FB;margin:24px 0">
                    <p style="color:#6C757D;font-size:12px;text-align:center">EventPlanner — Tanzania</p>
                  </div>
                </body>
                </html>
                """.formatted(fullName, resetUrl);
    }
}
