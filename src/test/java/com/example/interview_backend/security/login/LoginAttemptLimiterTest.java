package com.example.interview_backend.security.login;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoginAttemptLimiterTest {

    private static final Duration WINDOW = Duration.ofMinutes(15);
    private static final Duration LOCK = Duration.ofMinutes(15);
    private static final String EMAIL = "victim@intermate.site";
    private static final String IP = "203.0.113.10";

    private final Instant t0 = Instant.parse("2026-12-19T00:00:00Z");
    private final LoginAttemptLimiter limiter = new LoginAttemptLimiter(
            new LoginAttemptProperties(true, WINDOW, LOCK, 5, 20, 30));

    @Test
    void 같은_계정과_IP로_5번_실패하면_잠기고_남은_시간을_알려준다() {
        failTimes(4, EMAIL, IP, t0);
        assertThatCode(() -> limiter.checkAllowed(EMAIL, IP, t0)).doesNotThrowAnyException();

        limiter.recordFailure(EMAIL, IP, t0);

        assertThatThrownBy(() -> limiter.checkAllowed(EMAIL, IP, t0.plusSeconds(60)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("14분")
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.LOGIN_TOO_MANY_ATTEMPTS);
    }

    @Test
    void 잠금_시간이_지나면_다시_허용한다() {
        failTimes(5, EMAIL, IP, t0);

        assertThatCode(() -> limiter.checkAllowed(EMAIL, IP, t0.plus(LOCK)))
                .doesNotThrowAnyException();
    }

    @Test
    void 창이_지난_실패는_다시_센다() {
        failTimes(4, EMAIL, IP, t0);
        failTimes(4, EMAIL, IP, t0.plus(WINDOW));

        assertThatCode(() -> limiter.checkAllowed(EMAIL, IP, t0.plus(WINDOW))).doesNotThrowAnyException();
    }

    @Test
    void 비밀번호를_재설정하면_그_계정의_잠금만_풀린다() {
        failTimes(5, EMAIL, IP, t0);
        String other = "other@intermate.site";
        failTimes(5, other, IP, t0);

        limiter.clearAccount(EMAIL);

        assertThatCode(() -> limiter.checkAllowed(EMAIL, IP, t0)).doesNotThrowAnyException();
        assertThatThrownBy(() -> limiter.checkAllowed(other, IP, t0)).isInstanceOf(BusinessException.class);
    }

    @Test
    void 다른_IP에서는_계정_IP_제한에_걸리지_않는다() {
        failTimes(5, EMAIL, IP, t0);

        assertThatCode(() -> limiter.checkAllowed(EMAIL, "198.51.100.7", t0)).doesNotThrowAnyException();
    }

    @Test
    void 여러_IP에서_한_계정을_20번_실패하면_계정_전체가_잠긴다() {
        for (int i = 0; i < 20; i++) {
            limiter.recordFailure(EMAIL, "198.51.100." + i, t0);
        }

        assertThatThrownBy(() -> limiter.checkAllowed(EMAIL, "192.0.2.1", t0))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void 한_IP에서_여러_계정을_30번_실패하면_그_IP가_잠긴다() {
        for (int i = 0; i < 30; i++) {
            limiter.recordFailure("user" + i + "@intermate.site", IP, t0);
        }

        assertThatThrownBy(() -> limiter.checkAllowed("other@intermate.site", IP, t0))
                .isInstanceOf(BusinessException.class);
        assertThatCode(() -> limiter.checkAllowed("other@intermate.site", "192.0.2.1", t0))
                .doesNotThrowAnyException();
    }

    @Test
    void 로그인에_성공하면_계정_기록은_지우고_IP_기록은_남긴다() {
        for (int i = 0; i < 29; i++) {
            limiter.recordFailure("user" + i + "@intermate.site", IP, t0);
        }
        failTimes(4, EMAIL, IP, t0); // IP 실패는 33회째에 이미 30을 넘겨 잠긴다

        limiter.recordSuccess(EMAIL, IP);

        assertThatThrownBy(() -> limiter.checkAllowed(EMAIL, IP, t0))
                .as("공격자가 자기 계정 로그인으로 IP 카운터를 초기화하지 못한다")
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void 성공하면_계정_IP_실패_횟수가_초기화된다() {
        failTimes(4, EMAIL, IP, t0);
        limiter.recordSuccess(EMAIL, IP);
        failTimes(4, EMAIL, IP, t0);

        assertThatCode(() -> limiter.checkAllowed(EMAIL, IP, t0)).doesNotThrowAnyException();
    }

    @Test
    void 창과_잠금이_끝난_기록만_정리한다() {
        failTimes(5, EMAIL, IP, t0);                 // 잠김
        limiter.recordFailure("a@intermate.site", "192.0.2.1", t0.plus(Duration.ofMinutes(10)));
        int before = limiter.size();

        limiter.evictExpired(t0.plus(Duration.ofMinutes(14)));
        assertThat(limiter.size()).isEqualTo(before);

        limiter.evictExpired(t0.plus(Duration.ofMinutes(26)));
        assertThat(limiter.size()).isZero();
    }

    @Test
    void 꺼져_있으면_세지도_막지도_않는다() {
        LoginAttemptLimiter disabled = new LoginAttemptLimiter(
                new LoginAttemptProperties(false, WINDOW, LOCK, 5, 20, 30));
        for (int i = 0; i < 10; i++) {
            disabled.recordFailure(EMAIL, IP, t0);
        }

        assertThatCode(() -> disabled.checkAllowed(EMAIL, IP, t0)).doesNotThrowAnyException();
        assertThat(disabled.size()).isZero();
    }

    private void failTimes(int times, String email, String ip, Instant at) {
        for (int i = 0; i < times; i++) {
            limiter.recordFailure(email, ip, at);
        }
    }
}
