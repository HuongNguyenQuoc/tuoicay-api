package com.tramvuon.api.user;

import java.time.Instant;

public record UserResponse(
        Integer id,
        String email,
        String gardenName,
        Instant createdAt
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getGardenName(),
                user.getCreatedAt()
        );
    }
}
