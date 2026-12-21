package com.example.interview_backend.domain.grading;

import com.example.interview_backend.domain.grading.dto.DetectedMisconception;
import com.example.interview_backend.domain.grading.dto.KeyPointJudgement;
import com.example.interview_backend.domain.grading.dto.TechnicalGradingResult;
import com.example.interview_backend.domain.question.CriterionKind;
import com.example.interview_backend.domain.question.QuestionCriterion;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class ScoreCalculator {
    private final ScoringProperties scoringProperties;

    public int calculate(TechnicalGradingResult result, List<QuestionCriterion> criteria) {
        validateTotalWeight(criteria);

        Map<String, QuestionCriterion> criterionMap = criteria.stream()
                .collect(Collectors.toMap(
                        QuestionCriterion::getCode,
                        Function.identity()
                ));
        BigDecimal keyPointScore = calculateKeyPointScore(result.keyPoints(), criterionMap);
        BigDecimal misconceptionPenalty = calculateMisconceptionPenalty(result.misconceptions(), criterionMap);

        return keyPointScore
                .subtract(misconceptionPenalty)
                .max(BigDecimal.valueOf(scoringProperties.getMinScore()))
                .min(BigDecimal.valueOf(scoringProperties.getMaxScore()))
                .setScale(0, RoundingMode.HALF_UP)
                .intValue();
    }

    private BigDecimal calculateKeyPointScore(
            List<KeyPointJudgement> judgements,
            Map<String, QuestionCriterion> criterionMap
    ) {
        return judgements.stream()
                .map(judgement -> {
                    QuestionCriterion criterion = criterionMap.get(judgement.code());

                    BigDecimal factor = scoringProperties.getCoverage().get(judgement.coverage());

                    return BigDecimal.valueOf(criterion.getWeight())
                            .multiply(factor);
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal calculateMisconceptionPenalty(
            List<DetectedMisconception> misconceptions,
            Map<String, QuestionCriterion> criterionMap
    ) {
        return misconceptions.stream()
                .map(misconception ->
                        BigDecimal.valueOf(criterionMap.get(misconception.code()).getPenalty()

                        ))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void validateTotalWeight(List<QuestionCriterion> criteria) {
        int totalWeight = criteria.stream()
                .filter(c -> c.getKind() == CriterionKind.KEY_POINT)
                .mapToInt(QuestionCriterion::getWeight)
                .sum();
        if (totalWeight != scoringProperties.getMaxScore()) {
            throw new IllegalArgumentException(
                    "KEY_POINT weight 합은 " + scoringProperties.getMaxScore() + "이어야 합니다. 현재: " + totalWeight
            );
        }
    }
}
