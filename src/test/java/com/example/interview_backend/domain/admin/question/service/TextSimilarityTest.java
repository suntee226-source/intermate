package com.example.interview_backend.domain.admin.question.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class TextSimilarityTest {

    @Test
    void 띄어쓰기_문장부호_대소문자만_다르면_같다고_본다() {
        assertThat(TextSimilarity.dice("JPA N+1 문제란?", "jpa n+1문제란")).isEqualTo(1.0);
    }

    @Test
    void 표현이_조금_다른_같은_질문은_높고_주제가_다르면_낮다() {
        String original = "JPA에서 N+1 문제가 발생하는 원인과 해결 방법을 설명해주세요";
        double similar = TextSimilarity.dice(original, "JPA N+1 문제의 원인과 해결 방법은 무엇인가요?");
        double different = TextSimilarity.dice(original, "TCP 3-way handshake 과정을 설명해주세요");

        assertThat(similar).isGreaterThan(0.4);
        assertThat(different).isLessThan(0.25);
        assertThat(similar).isGreaterThan(different * 2);
    }

    @Test
    void 빈_문장은_0() {
        assertThat(TextSimilarity.dice("", "질문")).isZero();
        assertThat(TextSimilarity.dice(null, "질문")).isZero();
    }

    @Test
    void 같은_bigram_이_여러_번_나오면_횟수만큼만_겹친다() {
        // "aaaa"(aa×3) vs "aa"(aa×1) → 2*1 / (3+1)
        assertThat(TextSimilarity.dice("aaaa", "aa")).isCloseTo(0.5, within(1e-9));
    }
}
