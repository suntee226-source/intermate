package com.example.interview_backend.domain.mypage.dto;

import java.time.Instant;
import java.util.List;

public record InterviewDetailResponse(
        Long interviewId,
        String categoryName,
        String difficulty,
        Integer totalScore,
        Instant completedAt,
        List<InterviewAnswerDetailResponse> answers
) {
}
