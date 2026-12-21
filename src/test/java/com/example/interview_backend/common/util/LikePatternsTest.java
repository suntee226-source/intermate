package com.example.interview_backend.common.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LikePatternsTest {

    @Test
    void 와일드카드와_이스케이프_문자를_이스케이프한다() {
        assertThat(LikePatterns.contains(" 100%_달성! ")).isEqualTo("%100!%!_달성!!%");
    }

    @Test
    void 비어_있으면_조건_없음() {
        assertThat(LikePatterns.contains(null)).isNull();
        assertThat(LikePatterns.contains("  ")).isNull();
    }
}
