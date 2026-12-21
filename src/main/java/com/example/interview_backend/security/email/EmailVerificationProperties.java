package com.example.interview_backend.security.email;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "auth.email-verification")
public record EmailVerificationProperties(
        Duration codeTtl,
        Duration resendCooldown,
        int maxAttempts,
        Duration verifiedTtl
) {
}
