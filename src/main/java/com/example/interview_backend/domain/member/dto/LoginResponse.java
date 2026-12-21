package com.example.interview_backend.domain.member.dto;

/**
 * @param accessToken Authorization: Bearer 헤더에 넣어 보낼 토큰
 * @param tokenType   항상 "Bearer"
 * @param expiresIn   Access Token 유효 시간(초)
 */
public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiresIn
) {
    public static LoginResponse bearer(String accessToken, long expiresIn) {
        return new LoginResponse(accessToken, "Bearer", expiresIn);
    }
}
