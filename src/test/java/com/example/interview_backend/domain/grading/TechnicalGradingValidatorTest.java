package com.example.interview_backend.domain.grading;

import com.example.interview_backend.domain.category.Category;
import com.example.interview_backend.domain.grading.dto.DetectedMisconception;
import com.example.interview_backend.domain.grading.dto.KeyPointJudgement;
import com.example.interview_backend.domain.grading.dto.TechnicalGradingResult;
import com.example.interview_backend.domain.question.Question;
import com.example.interview_backend.domain.question.QuestionCriterion;
import com.example.interview_backend.domain.question.QuestionDifficulty;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TechnicalGradingValidatorTest {

    private final TechnicalGradingValidator validator = new TechnicalGradingValidator();
    private final List<QuestionCriterion> criteria = criteria();

    private static List<QuestionCriterion> criteria() {
        Question question = Question.technical(new Category("백엔드", null), "질문", "요지",
                QuestionDifficulty.BEGINNER);
        question.addKeyPoint("KP1", "포인트", 60);
        question.addKeyPoint("KP2", "포인트", 40);
        question.addMisconception("MC1", "오개념", 10);
        return question.getCriteria();
    }

    private static TechnicalGradingResult result(List<KeyPointJudgement> keyPoints,
                                                 List<DetectedMisconception> misconceptions) {
        return new TechnicalGradingResult(keyPoints, misconceptions, List.of(), List.of(), List.of(), false);
    }

    private static KeyPointJudgement kp(String code) {
        return new KeyPointJudgement(code, Coverage.FULL, "근거");
    }

    @Test
    void 모든_기준이_한_번씩_판정되면_통과한다() {
        List<String> errors = validator.validate(
                result(List.of(kp("KP1"), kp("KP2")), List.of(new DetectedMisconception("MC1", "근거"))),
                criteria);

        assertThat(errors).isEmpty();
    }

    @Test
    void 핵심_포인트_판정이_빠지면_실패한다() {
        List<String> errors = validator.validate(result(List.of(kp("KP1")), List.of()), criteria);

        assertThat(errors).containsExactly("판정이 누락된 핵심 포인트: [KP2]");
    }

    @Test
    void 기준에_없는_code는_실패한다() {
        List<String> errors = validator.validate(
                result(List.of(kp("KP1"), kp("KP2"), kp("KP3")), List.of(new DetectedMisconception("MC9", "근거"))),
                criteria);

        assertThat(errors).containsExactlyInAnyOrder(
                "채점 기준에 없는 핵심 포인트 code: KP3",
                "채점 기준에 없는 오개념 code: MC9");
    }

    @Test
    void 오개념_code를_핵심_포인트로_보내면_실패한다() {
        List<String> errors = validator.validate(result(List.of(kp("KP1"), kp("KP2"), kp("MC1")), List.of()),
                criteria);

        assertThat(errors).containsExactly("채점 기준에 없는 핵심 포인트 code: MC1");
    }

    @Test
    void code가_중복되면_실패한다() {
        List<String> errors = validator.validate(
                result(List.of(kp("KP1"), kp("KP1"), kp("KP2")),
                        List.of(new DetectedMisconception("MC1", "근거"), new DetectedMisconception("MC1", "근거"))),
                criteria);

        assertThat(errors).containsExactlyInAnyOrder("핵심 포인트 code 중복: KP1", "오개념 code 중복: MC1");
    }

    @Test
    void coverage나_PARTIAL의_evidence가_없으면_실패한다() {
        List<String> errors = validator.validate(
                result(List.of(new KeyPointJudgement("KP1", null, "근거"), new KeyPointJudgement("KP2", Coverage.PARTIAL, " ")),
                        List.of()),
                criteria);

        assertThat(errors).containsExactlyInAnyOrder("coverage 누락: KP1", "evidence 누락: KP2");
    }

    @Test
    void FULL의_evidence가_비어_있으면_실패한다() {
        List<String> errors = validator.validate(
                result(List.of(new KeyPointJudgement("KP1", Coverage.FULL, null), kp("KP2")), List.of()),
                criteria);

        assertThat(errors).containsExactly("evidence 누락: KP1");
    }

    @Test
    void NONE은_evidence가_비어_있어도_통과한다() {
        // 모든 포인트를 못 맞힌 답변에서 모델이 evidence를 비워 보내도 채점이 실패하지 않아야 한다 (#43)
        List<String> errors = validator.validate(
                result(List.of(new KeyPointJudgement("KP1", Coverage.NONE, null),
                                new KeyPointJudgement("KP2", Coverage.NONE, " ")),
                        List.of()),
                criteria);

        assertThat(errors).isEmpty();
    }

    @Test
    void 탐지된_오개념의_evidence가_비어_있으면_실패한다() {
        List<String> errors = validator.validate(
                result(List.of(kp("KP1"), kp("KP2")), List.of(new DetectedMisconception("MC1", ""))),
                criteria);

        assertThat(errors).containsExactly("evidence 누락: MC1");
    }
}
