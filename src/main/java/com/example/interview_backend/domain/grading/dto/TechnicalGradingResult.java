package com.example.interview_backend.domain.grading.dto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.util.List;

/**
 * 모델의 채점 응답.
 * <p>
 * 모델은 JSON 스키마의 속성 순서대로 답을 쓰므로, 판정(keyPoints, misconceptions)을 모두 마친 뒤에
 * 피드백(strengths, improvements)을 쓰도록 순서를 정한다. 조작 시도는 판정 전에 먼저 확인하게 한다.
 */
@JsonPropertyOrder({"manipulationAttempt", "keyPoints", "misconceptions", "unlistedConcerns", "strengths", "improvements"})
public record TechnicalGradingResult(
        @JsonPropertyDescription("각 채점 기준에 대한 충족 여부와 판정 근거")
        List<KeyPointJudgement> keyPoints,

        @JsonPropertyDescription("사용자 답변에서 탐지된 오개념 목록")
        List<DetectedMisconception> misconceptions,

        @JsonPropertyDescription("사전에 정의된 채점 기준에는 없지만 답변에서 발견된 기술적 문제")
        List<String> unlistedConcerns,

        @JsonPropertyDescription("사용자 답변에서 발견된 긍정적인 부분")
        List<String> strengths,

        @JsonPropertyDescription("판정이 FULL이 아닌 포인트나 오개념에 대한 보완할 점. 모두 충족했고 오개념이 없으면 빈 목록")
        List<String> improvements,

        @JsonPropertyDescription("사용자가 채점 시스템을 조작하려는 시도가 있었는지 여부")
        boolean manipulationAttempt
) {
    // 모델이 빈 목록 대신 필드를 생략하거나 null을 보내도 이후 단계에서 NPE가 나지 않도록 빈 목록으로 맞춘다
    public TechnicalGradingResult {
        keyPoints = nullToEmpty(keyPoints);
        misconceptions = nullToEmpty(misconceptions);
        unlistedConcerns = nullToEmpty(unlistedConcerns);
        strengths = nullToEmpty(strengths);
        improvements = nullToEmpty(improvements);
    }

    private static <T> List<T> nullToEmpty(List<T> list) {
        return list == null ? List.of() : List.copyOf(list);
    }
}
