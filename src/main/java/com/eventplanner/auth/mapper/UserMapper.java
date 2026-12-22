package com.eventplanner.auth.mapper;

import com.eventplanner.auth.dto.UserResponse;
import com.eventplanner.auth.entity.User;
import org.springframework.stereotype.Component;

/**
 * Mapper converting {@link User} entities into DTOs without exposing credentials.
 */
@Component
public class UserMapper {

    /**
     * Maps a {@link User} entity to a {@link UserResponse}.
     *
     * @param user persisted user entity
     * @return safe user DTO
     */
    public UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole()
        );
    }
}
