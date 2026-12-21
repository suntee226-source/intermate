package com.example.interview_backend.security.login;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * 이메일 로그인 실패 제한 (#88).
 * window 안에 실패가 기준 횟수에 이르면 lockDuration 동안 그 기준으로 로그인을 막는다.
 *
 * @param maxFailuresPerAccountIp 같은 계정 + 같은 IP: 한 곳에서 한 계정을 대입하는 공격
 * @param maxFailuresPerAccount   같은 계정, 모든 IP: 여러 IP로 한 계정을 대입하는 공격
 * @param maxFailuresPerIp        같은 IP, 모든 계정: 한 IP에서 여러 계정을 시도하는 크리덴셜 스터핑
 */
@ConfigurationProperties(prefix = "auth.login-attempt")
public record LoginAttemptProperties(
        boolean enabled,
        Duration window,
        Duration lockDuration,
        int maxFailuresPerAccountIp,
        int maxFailuresPerAccount,
        int maxFailuresPerIp
) {
}
