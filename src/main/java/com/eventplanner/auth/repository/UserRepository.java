package com.eventplanner.auth.repository;

import com.eventplanner.auth.entity.Role;
import com.eventplanner.auth.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Spring Data JPA repository for {@link User} persistence operations.
 */
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Finds a user by email case-insensitively.
     *
     * @param email user email address
     * @return optional matching user
     */
    Optional<User> findByEmailIgnoreCase(String email);

    /**
     * Checks whether an account already exists with the given email.
     *
     * @param email user email address
     * @return true if email is already registered
     */
    boolean existsByEmailIgnoreCase(String email);

    /**
     * Searches users by full name or email for admin management.
     *
     * @param fullNameQuery search keyword for full name
     * @param emailQuery    search keyword for email
     * @param pageable      pagination metadata
     * @return paginated user slice
     */
    Page<User> findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
            String fullNameQuery,
            String emailQuery,
            Pageable pageable
    );

    long countByRoleAndEnabledTrue(Role role);
}
