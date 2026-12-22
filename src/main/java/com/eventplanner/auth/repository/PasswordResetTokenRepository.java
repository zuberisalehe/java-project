package com.eventplanner.auth.repository;

import com.eventplanner.auth.entity.PasswordResetToken;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * Spring Data JPA repository for {@link PasswordResetToken} records.
 */
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    /**
     * Loads a password reset token along with its owning user by SHA-256 token hash.
     *
     * @param tokenHash SHA-256 hex digest of the raw reset token
     * @return optional token record
     */
    @EntityGraph(attributePaths = "user")
    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    /**
     * Deletes any existing reset tokens belonging to a user prior to issuing a fresh one.
     *
     * @param userId user identifier
     */
    @Modifying
    @Query("delete from PasswordResetToken t where t.user.id = :userId")
    void deleteByUserId(@Param("userId") Long userId);
}
