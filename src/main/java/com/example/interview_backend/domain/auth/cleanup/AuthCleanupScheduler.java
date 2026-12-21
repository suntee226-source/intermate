package com.example.interview_backend.domain.auth.cleanup;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * 서버가 여러 대여도 삭제는 멱등이라 동시에 돌아도 안전하므로 분산 락은 쓰지 않는다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "auth.cleanup", name = "enabled", havingValue = "true", matchIfMissing = true)
public class AuthCleanupScheduler {

    private final AuthCleanupService cleanupService;

    @Scheduled(cron = "${auth.cleanup.cron}", zone = "Asia/Seoul")
    public void run() {
        try {
            AuthCleanupResult result = cleanupService.cleanup(Instant.now());
            log.info("Auth cleanup done. refreshTokens={}, loginSessions={}, emailVerifications={}",
                    result.refreshTokens(), result.loginSessions(), result.emailVerifications());
        } catch (RuntimeException e) {
            // 실패해도 다음 주기에 다시 시도한다
            log.error("Auth cleanup failed.", e);
        }
    }
}
