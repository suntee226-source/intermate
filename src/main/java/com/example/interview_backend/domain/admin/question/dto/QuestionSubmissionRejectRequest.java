package com.example.interview_backend.domain.admin.question.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record QuestionSubmissionRejectRequest(
        @Schema(description = "반려 사유. 제출자에게 보인다")
        @NotBlank
        @Size(max = 500)
        String reason
) {
}
