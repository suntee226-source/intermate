package com.example.interview_backend.domain.admin.question.dto;

import com.example.interview_backend.domain.question.QuestionDifficulty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record SimilarQuestionResponse(
        Long questionId,
        String content,
        Long categoryId,
        String categoryName,
        QuestionDifficulty difficulty,
        @Schema(description = "출제 중인 질문인지")
        boolean active,
        @Schema(description = "꼬리 질문이면 메인 질문 id, 메인 질문이면 null")
        Long parentQuestionId,
        @Schema(description = "종합 유사도(0~100). 문장 유사도와 키워드 일치율의 평균")
        int similarity,
        @Schema(description = "띄어쓰기·문장부호를 뺀 문자 bigram 유사도(0~100)")
        int textSimilarity,
        @Schema(description = "이 질문에서 찾은 키워드")
        List<String> matchedKeywords
) {
}
