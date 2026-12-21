package com.example.interview_backend.domain.auth.dto;

import java.time.Instant;

public record AuthTokens(
        String accessToken,
        long accessTokenExpiresIn,
        String refreshToken,
        Instant refreshTokenExpiresAt
) {
}
