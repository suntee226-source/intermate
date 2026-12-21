package com.example.interview_backend.domain.grading.dto;

import java.util.List;

/**
 * AiFeedback.judgements 컬럼에 저장하는 기준별 판정 결과.
 * strengths·improvements·manipulationAttempt는 AiFeedback의 별도 컬럼에 저장하므로 포함하지 않는다.
 */
public record Judgements(
        List<StoredKeyPointJudgement> keyPoints,
        List<StoredMisconception> misconceptions,
        List<String> unlistedConcerns
) {
    public Judgements {
        keyPoints = keyPoints == null ? List.of() : List.copyOf(keyPoints);
        misconceptions = misconceptions == null ? List.of() : List.copyOf(misconceptions);
        unlistedConcerns = unlistedConcerns == null ? List.of() : List.copyOf(unlistedConcerns);
    }

    public static Judgements from(TechnicalGradingResult result) {
        return new Judgements(
                result.keyPoints().stream()
                        .map(k -> new StoredKeyPointJudgement(k.code(), k.coverage(), k.evidence()))
                        .toList(),
                result.misconceptions().stream()
                        .map(m -> new StoredMisconception(m.code(), m.evidence()))
                        .toList(),
                result.unlistedConcerns()
        );
    }
}
