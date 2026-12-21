package com.example.interview_backend.domain.auth.cleanup;

public record AuthCleanupResult(int refreshTokens, int loginSessions, int emailVerifications) {

    public int total() {
        return refreshTokens + loginSessions + emailVerifications;
    }
}
