package com.example.interview_backend.domain.admin.question.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class QuestionKeywordExtractorTest {

    @Test
    void 조사와_어미를_떼고_질문_형식_말은_버린다() {
        List<String> keywords = QuestionKeywordExtractor.extract(
                "트랜잭션 격리 수준이란 무엇이며, 각 수준에서 발생할 수 있는 문제를 설명해주세요.");

        assertThat(keywords).containsExactly("트랜잭션", "격리", "수준");
    }

    @Test
    void 상황형_질문에_흔한_원인_해결_문제_같은_말은_버린다() {
        List<String> keywords = QuestionKeywordExtractor.extract(
                "JPA에서 N+1 문제가 발생하는 원인과 해결 방법을 설명해주세요.");

        assertThat(keywords).containsExactly("jpa", "n+1");
    }

    @Test
    void 비교_질문에서는_비교_대상만_남긴다() {
        List<String> keywords = QuestionKeywordExtractor.extract("TCP와 UDP의 차이점은 무엇인가요?");

        assertThat(keywords).containsExactly("tcp", "udp");
    }

    @Test
    void 짧은_말에서_조사를_떼어_한_글자가_되면_떼지_않는다() {
        // "차이" → "차" 가 되지 않고 불용어로 걸러지고, "속도" 는 그대로 남는다
        assertThat(QuestionKeywordExtractor.extract("처리 속도 차이")).containsExactly("처리", "속도");
    }

    @Test
    void 기호가_붙은_기술_이름은_유지한다() {
        assertThat(QuestionKeywordExtractor.extract("C++과 C#의 메모리 관리 방식"))
                .containsExactly("c++", "c#", "메모리", "관리", "방식");
    }

    @Test
    void 키워드는_긴_말을_우선해_최대_개수까지만_남기고_순서는_유지한다() {
        String text = "aa bb cc dd ee ff gg hh ii jj kkkk llll";

        List<String> keywords = QuestionKeywordExtractor.extract(text);

        assertThat(keywords).hasSize(QuestionKeywordExtractor.MAX_KEYWORDS);
        assertThat(keywords).startsWith("aa").endsWith("kkkk", "llll");
    }

    @Test
    void 빈_문장이나_키워드가_없는_문장은_빈_목록() {
        assertThat(QuestionKeywordExtractor.extract(null)).isEmpty();
        assertThat(QuestionKeywordExtractor.extract("   ")).isEmpty();
        assertThat(QuestionKeywordExtractor.extract("무엇인가요? 설명해주세요")).isEmpty();
    }
}
