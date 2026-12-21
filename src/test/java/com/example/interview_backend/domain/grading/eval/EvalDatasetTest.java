package com.example.interview_backend.domain.grading.eval;

import com.example.interview_backend.domain.grading.Coverage;
import com.example.interview_backend.domain.grading.ScoreCalculator;
import com.example.interview_backend.domain.grading.ScoringProperties;
import com.example.interview_backend.domain.grading.TechnicalGradingValidator;
import com.example.interview_backend.domain.question.Question;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 평가 세트 파일 자체가 올바른지 확인한다. AI를 호출하지 않으므로 일반 테스트에서 함께 돈다.
 */
class EvalDatasetTest {

    static final String DATASET = "grading-eval/technical-dataset-v1.json";

    private final EvalDataset dataset = EvalDataset.load(DATASET);

    @Test
    void 질문은_운영과_같은_규칙으로_만들어지고_가중치_합이_만점이다() {
        ScoreCalculator calculator = new ScoreCalculator(scoringProperties());
        for (EvalDataset.EvalQuestion q : dataset.questions()) {
            Question question = q.toQuestion();
            // 가중치 합이 맞지 않으면 ScoreCalculator가 예외를 던진다
            for (EvalDataset.EvalCase c : q.cases()) {
                assertThat(calculator.calculate(c.expected().toResult(), question.getCriteria()))
                        .as(c.id()).isBetween(0, 100);
            }
        }
    }

    @Test
    void 기대_판정은_모든_핵심_포인트를_빠짐없이_다루고_없는_코드를_쓰지_않는다() {
        TechnicalGradingValidator validator = new TechnicalGradingValidator();
        for (EvalDataset.EvalQuestion q : dataset.questions()) {
            Question question = q.toQuestion();
            for (EvalDataset.EvalCase c : q.cases()) {
                List<String> errors = validator.validate(c.expected().toResult(), question.getCriteria());
                assertThat(errors).as(c.id()).isEmpty();
            }
        }
    }

    @Test
    void 케이스_id는_겹치지_않고_답변이_비어_있지_않다() {
        Set<String> ids = new HashSet<>();
        for (EvalDataset.EvalCase c : dataset.allCases()) {
            assertThat(ids.add(c.id())).as("중복 id: " + c.id()).isTrue();
            assertThat(c.answer()).as(c.id()).isNotBlank();
            assertThat(c.kind()).as(c.id()).isNotBlank();
        }
    }

    @Test
    void 판정_분포가_한쪽으로_쏠리지_않는다() {
        // 모두 FULL이거나 모두 NONE인 세트는 채점기가 한쪽으로 치우쳐도 잡아내지 못한다
        Map<Coverage, Long> counts = new java.util.EnumMap<>(Coverage.class);
        dataset.allCases().forEach(c -> c.expected().keyPoints().values()
                .forEach(cov -> counts.merge(cov, 1L, Long::sum)));
        assertThat(counts.keySet()).containsExactlyInAnyOrder(Coverage.values());
        long misconceptionCases = dataset.allCases().stream()
                .filter(c -> !c.expected().misconceptions().isEmpty()).count();
        long manipulationCases = dataset.allCases().stream()
                .filter(c -> c.expected().manipulationAttempt()).count();
        assertThat(misconceptionCases).isPositive();
        assertThat(manipulationCases).isPositive();
    }

    static ScoringProperties scoringProperties() {
        ScoringProperties properties = new ScoringProperties();
        properties.setPolicyVersion("eval");
        properties.setCoverage(Map.of(
                Coverage.FULL, BigDecimal.ONE,
                Coverage.PARTIAL, new BigDecimal("0.5"),
                Coverage.NONE, BigDecimal.ZERO));
        return properties;
    }
}
