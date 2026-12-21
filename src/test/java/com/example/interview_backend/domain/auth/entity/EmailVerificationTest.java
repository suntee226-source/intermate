package com.example.interview_backend.domain.auth.entity;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.common.util.HashUtils;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EmailVerificationTest {

    private static final Instant NOW = Instant.parse("2026-12-20T00:00:00Z");
    private static final Duration VERIFIED_TTL = Duration.ofMinutes(30);
    private static final int MAX_ATTEMPTS = 5;
    private static final String CODE_HASH = HashUtils.sha256Hex("123456");
    private static final String WRONG_HASH = HashUtils.sha256Hex("000000");

    @Test
    void 인증한_코드로_한_번만_쓸_수_있다() {
        EmailVerification v = verified();

        v.consumeWithCode(CODE_HASH, NOW, VERIFIED_TTL, MAX_ATTEMPTS);

        assertThat(v.isConsumed()).isTrue();
        assertError(() -> v.consumeWithCode(CODE_HASH, NOW, VERIFIED_TTL, MAX_ATTEMPTS), ErrorCode.EMAIL_NOT_VERIFIED);
    }

    @Test
    void 인증하지_않았으면_코드가_맞아도_쓸_수_없다() {
        EmailVerification v = issued();

        assertError(() -> v.consumeWithCode(CODE_HASH, NOW, VERIFIED_TTL, MAX_ATTEMPTS), ErrorCode.EMAIL_NOT_VERIFIED);
    }

    @Test
    void 인증_후_유효시간이_지나면_쓸_수_없다() {
        EmailVerification v = verified();

        assertError(() -> v.consumeWithCode(CODE_HASH, NOW.plus(VERIFIED_TTL), VERIFIED_TTL, MAX_ATTEMPTS),
                ErrorCode.EMAIL_NOT_VERIFIED);
    }

    @Test
    void 인증된_상태에서도_코드가_틀리면_시도로_세고_한도를_넘으면_막는다() {
        EmailVerification v = verified();

        for (int i = 0; i < MAX_ATTEMPTS; i++) {
            assertError(() -> v.consumeWithCode(WRONG_HASH, NOW, VERIFIED_TTL, MAX_ATTEMPTS),
                    ErrorCode.VERIFICATION_CODE_MISMATCH);
        }

        assertError(() -> v.consumeWithCode(CODE_HASH, NOW, VERIFIED_TTL, MAX_ATTEMPTS),
                ErrorCode.VERIFICATION_ATTEMPTS_EXCEEDED);
        assertThat(v.isConsumed()).isFalse();
    }

    private static EmailVerification issued() {
        return EmailVerification.issue("user@intermate.site", VerificationPurpose.PASSWORD_RESET, CODE_HASH,
                NOW.plusSeconds(300));
    }

    private static EmailVerification verified() {
        EmailVerification v = issued();
        v.verify(CODE_HASH, NOW, MAX_ATTEMPTS);
        return v;
    }

    private static void assertError(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(expected);
    }
}
