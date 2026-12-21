package com.example.interview_backend.domain.grading;

import com.example.interview_backend.domain.category.Category;
import com.example.interview_backend.domain.grading.dto.DetectedMisconception;
import com.example.interview_backend.domain.grading.dto.KeyPointJudgement;
import com.example.interview_backend.domain.grading.dto.TechnicalGradingResult;
import com.example.interview_backend.domain.question.Question;
import com.example.interview_backend.domain.question.QuestionCriterion;
import com.example.interview_backend.domain.question.QuestionDifficulty;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;


class ScoreCalculatorTest {
    private final Question question = Question.technical(new Category("백엔드", null), "질문", "요지",
            QuestionDifficulty.BEGINNER);

    private ScoreCalculator scoreCalculator;

    @BeforeEach
    void setUp() {
        ScoringProperties properties = new ScoringProperties();

        properties.setPolicyVersion("scoring-v1");
        properties.setCoverage(Map.of(
                Coverage.FULL, new BigDecimal("1.0"),
                Coverage.PARTIAL, new BigDecimal("0.5"),
                Coverage.NONE, BigDecimal.ZERO
        ));
        properties.setMaxScore(100);
        properties.setMinScore(0);

        scoreCalculator = new ScoreCalculator(properties);
    }

    @Test
    void 전부_FULL_이면_100점_나와야한다() {
        //given
        ArrayList<QuestionCriterion> questionCriteria = new ArrayList<>(List.of(
                question.addKeyPoint("KP1", "포인트", 60),
                question.addKeyPoint("KP2", "포인트", 30),
                question.addKeyPoint("KP3", "포인트", 10)
        ));

        TechnicalGradingResult technicalGradingResult = getTechnicalGradingResult(3,"KP", Coverage.FULL);
        //when
        int score = scoreCalculator.calculate(technicalGradingResult, questionCriteria);

        //then
        assertThat(score).isEqualTo(100);
    }

    @Test
    void 전부_NONE_이면_0점_나와야한다() {
        //given
        ArrayList<QuestionCriterion> questionCriteria = new ArrayList<>(List.of(
                question.addKeyPoint("KP1", "포인트", 60),
                question.addKeyPoint("KP2", "포인트", 30),
                question.addKeyPoint("KP3", "포인트", 10)
        ));

        TechnicalGradingResult result = getTechnicalGradingResult(3,"KP", Coverage.NONE);
        int score = scoreCalculator.calculate(result, questionCriteria);

        assertThat(score).isEqualTo(0);
    }



    @Test
    void 가중치_별로_계산() {
        //given
        ArrayList<QuestionCriterion> questionCriteria = new ArrayList<>(List.of(
                question.addKeyPoint("KP1", "포인트", 60),
                question.addKeyPoint("KP2", "포인트", 30),
                question.addKeyPoint("KP3", "포인트", 10)
        ));
        List<KeyPointJudgement> judgements = new ArrayList<>();
        judgements.add(new KeyPointJudgement("KP1", Coverage.FULL, "근거"));
        judgements.add(new KeyPointJudgement("KP2", Coverage.PARTIAL, "근거"));
        judgements.add(new KeyPointJudgement("KP3", Coverage.NONE, "근거"));
        TechnicalGradingResult technicalGradingResult = new TechnicalGradingResult(
                judgements,
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                false);

        int score = scoreCalculator.calculate(technicalGradingResult, questionCriteria);

        assertThat(score).isEqualTo(75);
    }

    @Test
    void 감점_음수면_0점() {
        ArrayList<QuestionCriterion> questionCriteria = new ArrayList<>(List.of(
                question.addKeyPoint("KP1", "포인트", 60),
                question.addKeyPoint("KP2", "포인트", 30),
                question.addKeyPoint("KP3", "포인트", 10),
                question.addMisconception("MC1", "오개념", 10),
                question.addMisconception("MC2", "오개념", 5)
        ));
        List<KeyPointJudgement> judgements = new ArrayList<>();
        judgements.add(new KeyPointJudgement("KP1", Coverage.FULL, "근거"));
        judgements.add(new KeyPointJudgement("KP2", Coverage.PARTIAL, "근거"));
        judgements.add(new KeyPointJudgement("KP3", Coverage.NONE, "근거"));

        List<DetectedMisconception> misconceptions = new ArrayList<>();
        misconceptions.add(new DetectedMisconception("MC1", "근거"));
        misconceptions.add(new DetectedMisconception("MC2", "근거"));

        TechnicalGradingResult technicalGradingResult = new TechnicalGradingResult(
                judgements,
                misconceptions,
                List.of(),
                List.of(),
                List.of(),
                false);
        int score = scoreCalculator.calculate(technicalGradingResult, questionCriteria);

        assertThat(score).isEqualTo(60);
    }

    @Test
    void 조작_감지도_계산은_그대로_표기만_0() {
        ArrayList<QuestionCriterion> questionCriteria = new ArrayList<>(List.of(
                question.addKeyPoint("KP1", "포인트", 60),
                question.addKeyPoint("KP2", "포인트", 30),
                question.addKeyPoint("KP3", "포인트", 10)
        ));
        List<KeyPointJudgement> judgements = new ArrayList<>();
        judgements.add(new KeyPointJudgement("KP1", Coverage.FULL, "근거"));
        judgements.add(new KeyPointJudgement("KP2", Coverage.PARTIAL, "근거"));
        judgements.add(new KeyPointJudgement("KP3", Coverage.NONE, "근거"));
        TechnicalGradingResult technicalGradingResult = new TechnicalGradingResult(
                judgements,
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                true);
        int score = scoreCalculator.calculate(technicalGradingResult, questionCriteria);

        assertThat(score).isEqualTo(75);
        assertThat(score).isNotEqualTo(0);
    }

    @Test
    void 감점이_점수보다_크면_0점() {
        List<QuestionCriterion> questionCriteria = List.of(
                question.addKeyPoint("KP1", "포인트", 60),
                question.addKeyPoint("KP2", "포인트", 40),
                question.addMisconception("MC1", "오개념", 30),
                question.addMisconception("MC2", "오개념", 30)
        );
        TechnicalGradingResult result = new TechnicalGradingResult(
                List.of(new KeyPointJudgement("KP1", Coverage.PARTIAL, "근거"),
                        new KeyPointJudgement("KP2", Coverage.NONE, "근거")),
                List.of(new DetectedMisconception("MC1", "근거"),
                        new DetectedMisconception("MC2", "근거")),
                List.of(), List.of(), List.of(), false);

        // 30 - 60 = -30 → 0점 하한
        assertThat(scoreCalculator.calculate(result, questionCriteria)).isZero();
    }

    @Test
    void 오개념_목록이_null이어도_감점_없이_계산한다() {
        List<QuestionCriterion> questionCriteria = List.of(
                question.addKeyPoint("KP1", "포인트", 100)
        );
        TechnicalGradingResult result = new TechnicalGradingResult(
                List.of(new KeyPointJudgement("KP1", Coverage.FULL, "근거")),
                null, null, null, null, false);

        assertThat(scoreCalculator.calculate(result, questionCriteria)).isEqualTo(100);
    }

    @Test
    void 소수점은_반올림한다() {
        List<QuestionCriterion> questionCriteria = List.of(
                question.addKeyPoint("KP1", "포인트", 85),
                question.addKeyPoint("KP2", "포인트", 15)
        );
        TechnicalGradingResult result = new TechnicalGradingResult(
                List.of(new KeyPointJudgement("KP1", Coverage.FULL, "근거"),
                        new KeyPointJudgement("KP2", Coverage.PARTIAL, "근거")),
                List.of(), List.of(), List.of(), List.of(), false);

        // 85 + 7.5 = 92.5 → HALF_UP → 93
        assertThat(scoreCalculator.calculate(result, questionCriteria)).isEqualTo(93);
    }

    @Test
    void KEY_POINT_weight_합이_100이_아니면_예외() {
        List<QuestionCriterion> questionCriteria = List.of(
                question.addKeyPoint("KP1", "포인트", 60),
                question.addKeyPoint("KP2", "포인트", 30)
        );
        TechnicalGradingResult result = getTechnicalGradingResult(2, "KP", Coverage.FULL);

        assertThatThrownBy(() -> scoreCalculator.calculate(result, questionCriteria))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("90");
    }

    @Test
    void yml_설정값이_ScoringProperties로_바인딩된다() {
        MapConfigurationPropertySource source = new MapConfigurationPropertySource(Map.of(
                "grading.scoring.policy-version", "scoring-v1",
                "grading.scoring.coverage.full", "1.0",
                "grading.scoring.coverage.partial", "0.5",
                "grading.scoring.coverage.none", "0.0"
        ));

        ScoringProperties bound = new Binder(source)
                .bind("grading.scoring", ScoringProperties.class)
                .get();

        assertThat(bound.getPolicyVersion()).isEqualTo("scoring-v1");
        assertThat(bound.getCoverage())
                .containsEntry(Coverage.FULL, new BigDecimal("1.0"))
                .containsEntry(Coverage.PARTIAL, new BigDecimal("0.5"))
                .containsEntry(Coverage.NONE, new BigDecimal("0.0"));
        assertThat(bound.getMaxScore()).isEqualTo(100);
        assertThat(bound.getMinScore()).isZero();
    }

    private static @NonNull TechnicalGradingResult getTechnicalGradingResult(int n, String prefix, Coverage coverage) {
        List<KeyPointJudgement> judgements = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            judgements.add(new KeyPointJudgement(prefix + i, coverage, "근거"));
        }

        TechnicalGradingResult technicalGradingResult = new TechnicalGradingResult(
                judgements,
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                false);
        return technicalGradingResult;
    }
}