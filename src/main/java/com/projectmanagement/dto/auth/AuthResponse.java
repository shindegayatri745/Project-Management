package com.projectmanagement.dto.auth;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresInMs,
        UserSummaryDto user
) {
    public AuthResponse(String accessToken, long expiresInMs, UserSummaryDto user) {
        this(accessToken, "Bearer", expiresInMs, user);
    }
}
