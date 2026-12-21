package com.example.interview_backend.domain.grading.dto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

public record DetectedMisconception(
        @JsonPropertyDescription("탐지된 오개념의 ID (예: MC1)")
        String code,
        @JsonPropertyDescription("사용자 답변에서 해당 오개념이 드러난 구체적인 문장이나 내용")
        String evidence
) {
}
