package com.example.interview_backend.domain.auth.cleanup;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuthCleanupPropertiesTest {

    @Test
    void 보관_기간이_양수면_생성된다() {
        AuthCleanupProperties properties = new AuthCleanupProperties(true, "0 0 4 * * *", Duration.ofDays(7));

        assertThat(properties.retention()).isEqualTo(Duration.ofDays(7));
    }

    @Test
    void 보관_기간이_없거나_0_이하면_거부한다() {
        assertThatThrownBy(() -> new AuthCleanupProperties(true, "0 0 4 * * *", null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new AuthCleanupProperties(true, "0 0 4 * * *", Duration.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new AuthCleanupProperties(true, "0 0 4 * * *", Duration.ofDays(-1)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
