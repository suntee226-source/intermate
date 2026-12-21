package com.example.interview_backend.domain.category.dto;

import com.example.interview_backend.domain.question.QuestionDifficulty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.Map;

public record CategoryResponse(
        Long id,
        String name,
        @Schema(description = "난이도별 출제할 수 있는 질문 수 (하위 카테고리 포함, 꼬리 질문 제외). "
                + "면접 시작의 questionCount는 이 수를 넘을 수 없다. 질문이 없는 난이도는 0",
                example = "{\"BEGINNER\": 5, \"INTERMEDIATE\": 3, \"ADVANCED\": 1}")
        Map<QuestionDifficulty, Integer> questionCounts,
        @Schema(description = "하위 카테고리. 상위 카테고리를 고르면 하위 카테고리의 질문도 함께 출제된다")
        List<CategoryResponse> children
) {
}
