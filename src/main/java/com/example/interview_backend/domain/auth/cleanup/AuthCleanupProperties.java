package com.example.interview_backend.domain.auth.cleanup;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * @param enabled   false 면 정리 스케줄러를 등록하지 않는다
 * @param cron      정리 실행 주기 (Spring 6자리 cron, Asia/Seoul 기준)
 * @param retention 만료·폐기된 뒤에도 남겨 두는 기간. 이 기간이 지난 행만 삭제한다
 */
@ConfigurationProperties(prefix = "auth.cleanup")
public record AuthCleanupProperties(
        boolean enabled,
        String cron,
        Duration retention
) {

    public AuthCleanupProperties {
        if (retention == null || retention.isNegative() || retention.isZero()) {
            throw new IllegalArgumentException("auth.cleanup.retention 은 0보다 커야 합니다.");
        }
    }
}
