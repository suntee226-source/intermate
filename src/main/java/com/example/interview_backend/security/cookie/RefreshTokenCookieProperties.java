package com.example.interview_backend.security.cookie;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "auth.refresh-cookie")
public record RefreshTokenCookieProperties(
        boolean secure,
        String sameSite,
        String domain
) {
}
