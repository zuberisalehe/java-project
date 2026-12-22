package com.eventplanner.auth.service;

import com.eventplanner.auth.entity.User;
import com.eventplanner.auth.repository.UserRepository;
import com.eventplanner.auth.security.UserPrincipal;
import com.eventplanner.shared.exception.ResourceNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Resolves the authenticated user's database ID and display name from Spring Security's
 * {@link Authentication} without exposing repository lookups to controllers.
 */
@Service
@Transactional(readOnly = true)
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Extracts the authenticated user's ID, supporting both {@link UserPrincipal} and
     * standard Spring Security test principals such as {@code @WithMockUser}.
     *
     * @param authentication current Spring Security authentication
     * @return authenticated user ID
     */
    public Long requireUserId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResourceNotFoundException("Authenticated user not found");
        }
        if (authentication.getPrincipal() instanceof UserPrincipal principal) {
            return principal.getId();
        }
        return userRepository.findByEmailIgnoreCase(authentication.getName())
                .map(User::getId)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }

    /**
     * Extracts the authenticated user's display name for UI greetings.
     *
     * @param authentication current Spring Security authentication
     * @return full name or email fallback
     */
    public String resolveDisplayName(Authentication authentication) {
        if (authentication == null) {
            return "User";
        }
        if (authentication.getPrincipal() instanceof UserPrincipal principal) {
            return principal.getFullName();
        }
        return userRepository.findByEmailIgnoreCase(authentication.getName())
                .map(User::getFullName)
                .orElse(authentication.getName());
    }
}
