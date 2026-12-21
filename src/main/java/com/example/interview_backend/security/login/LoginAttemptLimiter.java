package com.example.interview_backend.security.login;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 이메일 로그인 실패 횟수를 세고, 기준을 넘으면 일정 시간 로그인을 막는다 (#88).
 *
 * <p>운영 앱이 컨테이너 1개라 메모리에 기록한다. 재시작·배포하면 기록이 사라지고,
 * 앱을 여러 대로 늘리면 Redis 같은 공유 저장소로 옮겨야 한다.
 *
 * <p>계정 키에는 정규화한 이메일을 쓴다. 없는 이메일도 똑같이 세서 계정 존재 여부를 드러내지 않는다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoginAttemptLimiter {

    private final LoginAttemptProperties properties;
    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();

    /** 막혀 있으면 429 {@code LOGIN_TOO_MANY_ATTEMPTS}. 비밀번호를 확인하기 전에 부른다. */
    public void checkAllowed(String email, String ip, Instant now) {
        if (!properties.enabled()) {
            return;
        }
        Instant lockedUntil = null;
        for (Rule rule : rules(email, ip)) {
            Attempts entry = attempts.get(rule.key());
            if (entry != null && entry.isLocked(now)
                    && (lockedUntil == null || entry.lockedUntil.isAfter(lockedUntil))) {
                lockedUntil = entry.lockedUntil;
            }
        }
        if (lockedUntil != null) {
            throw new BusinessException(message(Duration.between(now, lockedUntil)), ErrorCode.LOGIN_TOO_MANY_ATTEMPTS);
        }
    }

    /** 이메일이 없거나 비밀번호가 틀렸을 때. */
    public void recordFailure(String email, String ip, Instant now) {
        if (!properties.enabled()) {
            return;
        }
        for (Rule rule : rules(email, ip)) {
            Attempts entry = attempts.compute(rule.key(),
                    (key, current) -> (current == null ? new Attempts() : current)
                            .fail(now, properties.window(), rule.maxFailures(), properties.lockDuration()));
            if (entry.lockedUntil != null && entry.lockedUntil.equals(now.plus(properties.lockDuration()))) {
                log.warn("Login locked. rule={}, ip={}, until={}", rule.name(), ip, entry.lockedUntil);
            }
        }
    }

    /**
     * 비밀번호가 맞으면 그 계정의 실패 기록을 지운다.
     * IP 기록은 남긴다. 지우면 공격자가 자기 계정으로 한 번씩 로그인해 IP 카운터를 계속 초기화할 수 있다.
     */
    public void recordSuccess(String email, String ip) {
        if (!properties.enabled()) {
            return;
        }
        attempts.remove(accountIpKey(email, ip));
        attempts.remove(accountKey(email));
    }

    /**
     * 비밀번호를 재설정하면 그 계정의 실패 기록과 잠금을 모두 지운다 (#97).
     * 이메일 인증으로 본인임을 확인했으므로, 남이 일부러 걸어 둔 잠금도 풀어준다. IP 기록은 남긴다.
     */
    public void clearAccount(String email) {
        if (!properties.enabled()) {
            return;
        }
        String accountIpPrefix = "account-ip:" + email + "|";
        attempts.keySet().removeIf(key -> key.equals(accountKey(email)) || key.startsWith(accountIpPrefix));
    }

    /** 창도 잠금도 끝난 기록을 지운다. 지우지 않으면 시도한 이메일·IP 수만큼 메모리가 늘어난다. */
    @Scheduled(fixedDelayString = "${auth.login-attempt.cleanup-interval:10m}")
    public void evictExpired() {
        evictExpired(Instant.now());
    }

    void evictExpired(Instant now) {
        attempts.values().removeIf(entry -> entry.isExpired(now, properties.window()));
    }

    int size() {
        return attempts.size();
    }

    private List<Rule> rules(String email, String ip) {
        return List.of(
                new Rule("account-ip", accountIpKey(email, ip), properties.maxFailuresPerAccountIp()),
                new Rule("account", accountKey(email), properties.maxFailuresPerAccount()),
                new Rule("ip", "ip:" + ip, properties.maxFailuresPerIp()));
    }

    private static String accountIpKey(String email, String ip) {
        return "account-ip:" + email + "|" + ip;
    }

    private static String accountKey(String email) {
        return "account:" + email;
    }

    private static String message(Duration remaining) {
        long minutes = Math.max(1, (remaining.toSeconds() + 59) / 60);
        return "로그인 시도가 너무 많습니다. " + minutes + "분 뒤에 다시 시도해주세요.";
    }

    private record Rule(String name, String key, int maxFailures) {
    }

    /** compute 안에서만 바꾸므로 키마다 한 스레드씩 갱신된다. */
    private static final class Attempts {
        private Instant windowStart;
        private int failures;
        private Instant lockedUntil;

        Attempts fail(Instant now, Duration window, int maxFailures, Duration lockDuration) {
            if (isLocked(now)) {
                return this; // 잠긴 동안의 시도는 checkAllowed 에서 막히므로 여기까지 오지 않는다
            }
            if (windowStart == null || !now.isBefore(windowStart.plus(window))) {
                windowStart = now;
                failures = 0;
                lockedUntil = null;
            }
            failures++;
            if (failures >= maxFailures) {
                lockedUntil = now.plus(lockDuration);
                windowStart = null;
                failures = 0;
            }
            return this;
        }

        boolean isLocked(Instant now) {
            return lockedUntil != null && now.isBefore(lockedUntil);
        }

        boolean isExpired(Instant now, Duration window) {
            boolean windowOver = windowStart == null || !now.isBefore(windowStart.plus(window));
            return windowOver && !isLocked(now);
        }
    }
}
