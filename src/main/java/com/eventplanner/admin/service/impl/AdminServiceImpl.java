package com.eventplanner.admin.service.impl;

import com.eventplanner.admin.dto.AdminStatsResponse;
import com.eventplanner.admin.dto.AdminUserResponse;
import com.eventplanner.admin.service.AdminService;
import com.eventplanner.auth.entity.Role;
import com.eventplanner.auth.entity.User;
import com.eventplanner.auth.repository.UserRepository;
import com.eventplanner.event.repository.EventRepository;
import com.eventplanner.guest.entity.RsvpStatus;
import com.eventplanner.guest.repository.GuestRepository;
import com.eventplanner.notification.entity.NotificationStatus;
import com.eventplanner.notification.repository.NotificationLogRepository;
import com.eventplanner.shared.dto.PageResponse;
import com.eventplanner.shared.exception.BusinessValidationException;
import com.eventplanner.shared.exception.ResourceNotFoundException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Administrative user management and platform aggregates.
 */
@Service
@Transactional
public class AdminServiceImpl implements AdminService {

    private final UserRepository userRepository;
    private final EventRepository eventRepository;
    private final GuestRepository guestRepository;
    private final NotificationLogRepository notificationLogRepository;

    public AdminServiceImpl(
            UserRepository userRepository,
            EventRepository eventRepository,
            GuestRepository guestRepository,
            NotificationLogRepository notificationLogRepository) {
        this.userRepository = userRepository;
        this.eventRepository = eventRepository;
        this.guestRepository = guestRepository;
        this.notificationLogRepository = notificationLogRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AdminUserResponse> listUsers(String keyword, Pageable pageable) {
        String cleanKeyword = keyword == null || keyword.isBlank() ? null : keyword.trim();
        var users = cleanKeyword == null
                ? userRepository.findAll(pageable)
                : userRepository.findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
                        cleanKeyword, cleanKeyword, pageable);
        return PageResponse.from(users.map(this::toResponse));
    }

    @Override
    public AdminUserResponse setUserEnabled(Long userId, boolean enabled, Long actingUserId) {
        User user = findUser(userId);
        if (!enabled && userId.equals(actingUserId)) {
            throw new BusinessValidationException("enabled", "You cannot disable your own account.");
        }
        ensureActiveAdministratorRemains(user, enabled);
        user.setEnabled(enabled);
        return toResponse(userRepository.save(user));
    }

    @Override
    public void deleteUser(Long userId, Long actingUserId) {
        User user = findUser(userId);
        if (userId.equals(actingUserId)) {
            throw new BusinessValidationException("userId", "You cannot delete your own account.");
        }
        ensureActiveAdministratorRemains(user, false);
        userRepository.delete(user);
    }

    @Override
    @Transactional(readOnly = true)
    public AdminStatsResponse getStats() {
        return new AdminStatsResponse(
                userRepository.count(),
                eventRepository.count(),
                guestRepository.count(),
                guestRepository.countByStatusNot(RsvpStatus.PENDING),
                notificationLogRepository.countByStatus(NotificationStatus.SENT),
                notificationLogRepository.countByStatus(NotificationStatus.FAILED)
        );
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private void ensureActiveAdministratorRemains(User user, boolean enabled) {
        if (user.getRole() == Role.ADMIN && user.isEnabled() && !enabled
                && userRepository.countByRoleAndEnabledTrue(Role.ADMIN) <= 1) {
            throw new BusinessValidationException(
                    "enabled", "The last active administrator cannot be disabled or deleted.");
        }
    }

    private AdminUserResponse toResponse(User user) {
        return new AdminUserResponse(user.getId(), user.getFullName(), user.getEmail(),
                user.getRole(), user.isEnabled(), user.getCreatedAt());
    }
}
