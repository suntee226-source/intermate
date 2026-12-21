package com.example.interview_backend.domain.grading.dto;

import com.example.interview_backend.domain.grading.Coverage;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

/**
 * 핵심 포인트 하나의 판정.
 * <p>
 * 모델은 JSON 스키마의 속성 순서대로 답을 쓴다. 근거를 먼저 쓰고 판정하도록 evidence를 coverage보다 앞에 둔다.
 * (순서를 정하지 않으면 스키마가 알파벳순이 되어 판정을 먼저 쓰고 근거를 맞춰 쓰게 된다)
 */
@JsonPropertyOrder({"code", "evidence", "coverage"})
public record KeyPointJudgement(
        @JsonPropertyDescription("채점 기준의 ID (예: KP1)")
        String code,
        @JsonPropertyDescription("해당 채점 기준의 충족 정도. 앞서 쓴 evidence만 보고 FULL, PARTIAL, NONE 중 하나로 판정")
        Coverage coverage,
        @JsonPropertyDescription("판정보다 먼저 쓰는 근거. 답변에서 이 기준과 관련된 부분을 원문 그대로 인용한다. 관련 부분이 전혀 없으면 무엇이 빠졌는지 한 문장으로 적는다")
        String evidence
) {
}
