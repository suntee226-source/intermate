package com.example.interview_backend.domain.mypage.service;

import com.example.interview_backend.domain.category.Category;
import com.example.interview_backend.domain.grading.Coverage;
import com.example.interview_backend.domain.grading.JudgementsJsonConverter;
import com.example.interview_backend.domain.mypage.dto.AnswerAnalysis;
import com.example.interview_backend.domain.mypage.dto.AnswerAnalysis.KeyPointAnalysis;
import com.example.interview_backend.domain.mypage.dto.AnswerAnalysis.MisconceptionAnalysis;
import com.example.interview_backend.domain.question.Question;
import com.example.interview_backend.domain.question.QuestionDifficulty;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class AnswerAnalysisFactoryTest {

    private final AnswerAnalysisFactory factory =
            new AnswerAnalysisFactory(new JudgementsJsonConverter(JsonMapper.builder().build()));

    private Question question;

    @BeforeEach
    void setUp() {
        question = Question.technical(new Category("프론트엔드", null), "가상 DOM이란?", "모범 답안", QuestionDifficulty.BEGINNER);
        question.addKeyPoint("KP1", "변경 전후 가상 DOM을 비교한다", 50);
        question.addKeyPoint("KP2", "바뀐 부분만 실제 DOM에 반영한다", 50);
        question.addMisconception("MC1", "가상 DOM이 항상 더 빠르다", 20);
    }

    @Test
    void 판정을_핵심_포인트_내용과_단계로_풀어준다() {
        String json = """
                {"keyPoints":[
                    {"code":"KP1","coverage":"FULL","evidence":"전후를 비교합니다"},
                    {"code":"KP2","coverage":"NONE","evidence":""}],
                 "misconceptions":[{"code":"MC1","evidence":"항상 빠릅니다"}],
                 "unlistedConcerns":[]}
                """;

        AnswerAnalysis analysis = factory.create(json, question);

        assertThat(analysis.keyPoints())
                .extracting(KeyPointAnalysis::code, KeyPointAnalysis::label, KeyPointAnalysis::coverage, KeyPointAnalysis::evidence)
                .containsExactly(
                        tuple("KP1", "변경 전후 가상 DOM을 비교한다", Coverage.FULL, "전후를 비교합니다"),
                        tuple("KP2", "바뀐 부분만 실제 DOM에 반영한다", Coverage.NONE, null));
        assertThat(analysis.misconceptions())
                .extracting(MisconceptionAnalysis::code, MisconceptionAnalysis::label, MisconceptionAnalysis::evidence)
                .containsExactly(tuple("MC1", "가상 DOM이 항상 더 빠르다", "항상 빠릅니다"));
    }

    @Test
    void 질문에_없는_기준_code는_code를_라벨로_쓴다() {
        String json = """
                {"keyPoints":[{"code":"KP9","coverage":"PARTIAL","evidence":"근거"}]}
                """;

        AnswerAnalysis analysis = factory.create(json, question);

        assertThat(analysis.keyPoints()).extracting(KeyPointAnalysis::label).containsExactly("KP9");
        assertThat(analysis.misconceptions()).isEmpty();
    }

    @Test
    void 판정이_없거나_읽을_수_없으면_빈_분석이다() {
        assertThat(factory.create(null, question)).isEqualTo(AnswerAnalysis.EMPTY);
        assertThat(factory.create(" ", question)).isEqualTo(AnswerAnalysis.EMPTY);
        assertThat(factory.create("not json", question)).isEqualTo(AnswerAnalysis.EMPTY);
    }
}
