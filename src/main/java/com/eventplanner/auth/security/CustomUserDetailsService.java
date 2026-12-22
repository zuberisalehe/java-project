package com.eventplanner.auth.security;

import com.eventplanner.auth.entity.User;
import com.eventplanner.auth.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Loads {@link User} entities as {@link UserPrincipal} instances by email address.
 * Supports both Thymeleaf session authentication and JWT token validation.
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Locates a user by email (used as the Spring Security username).
     *
     * @param email the account email address
     * @return populated {@link UserPrincipal}
     * @throws UsernameNotFoundException if no account matches the email
     */
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException("No account found for email: " + email));
        return new UserPrincipal(user);
    }
}
