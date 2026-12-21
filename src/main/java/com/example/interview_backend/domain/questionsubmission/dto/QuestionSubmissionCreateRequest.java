package com.example.interview_backend.domain.questionsubmission.dto;

import com.example.interview_backend.domain.question.QuestionDifficulty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record QuestionSubmissionCreateRequest(
        @Schema(description = "질문을 넣을 카테고리")
        @NotNull
        Long categoryId,
        @NotNull
        QuestionDifficulty difficulty,
        @Schema(description = "건의할 면접 질문", maxLength = 1000)
        @NotBlank
        @Size(max = 1000)
        String content,
        @Schema(description = "생각하는 모범 답안 (선택)", maxLength = 3000)
        @Size(max = 3000)
        String modelAnswer
) {
}
