package com.example.interview_backend.domain.mypage.dto;

public record CategoryStatResponse(
        Long categoryId, String categoryName, String parentName,
        double avgScore, long answerCount, long perfectCount,
        String level
) {
}
