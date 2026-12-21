package com.example.interview_backend.security.jwt;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param secret                      Base64 인코딩된 HS256 서명 키 (디코딩 후 32바이트 이상)
 * @param accessTokenValiditySeconds  Access Token 유효 시간(초)
 * @param refreshTokenValiditySeconds Refresh Token·로그인 세션 유효 시간(초)
 */
@ConfigurationProperties(prefix = "jwt")
public record JwtProperties(
        String secret,
        long accessTokenValiditySeconds,
        long refreshTokenValiditySeconds
) {
}
