package com.tramvuon.api.auth;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresInMinutes,
        Integer userId,
        String email,
        String gardenName
) {
}
