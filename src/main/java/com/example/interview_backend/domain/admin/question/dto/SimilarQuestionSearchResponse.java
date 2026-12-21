package com.example.interview_backend.domain.admin.question.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record SimilarQuestionSearchResponse(
        @Schema(description = "검색에 쓴 키워드. 비어 있으면 키워드를 뽑지 못해 검색하지 않은 것")
        List<String> keywords,
        @Schema(description = "유사도가 높은 순")
        List<SimilarQuestionResponse> questions
) {
}
