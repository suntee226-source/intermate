package com.example.interview_backend.domain.interview.dto;

import com.example.interview_backend.domain.question.QuestionDifficulty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record SessionStartRequest(
        @Schema(description = "면접 카테고리. 상위 카테고리를 고르면 하위 카테고리의 질문도 출제된다")
        @NotNull
        Long categoryId,
        @NotNull
        QuestionDifficulty difficulty,
        @Schema(description = "출제할 질문 수 (꼬리 질문 제외). 생략하면 5", minimum = "1", maximum = "10")
        @Min(1)
        @Max(10)
        Integer questionCount
) {
    public static final int DEFAULT_QUESTION_COUNT = 5;

    public int questionCountOrDefault() {
        return questionCount == null ? DEFAULT_QUESTION_COUNT : questionCount;
    }
}
