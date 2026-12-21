package com.example.interview_backend.domain.admin.question.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SimilarQuestionSearchRequest(
        @Schema(description = "비교할 질문 문장")
        @NotBlank
        @Size(max = 1000)
        String content,
        @Schema(description = "최대 결과 수. 생략하면 10", minimum = "1", maximum = "50")
        @Min(1)
        @Max(50)
        Integer limit
) {
}
