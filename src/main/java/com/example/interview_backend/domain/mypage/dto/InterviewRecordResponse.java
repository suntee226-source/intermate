package com.example.interview_backend.domain.mypage.dto;

public record InterviewRecordResponse(
        Long interviewId,
        String categoryName,
        String difficulty,
        Integer totalScore,
        String completeAt
) {
}
