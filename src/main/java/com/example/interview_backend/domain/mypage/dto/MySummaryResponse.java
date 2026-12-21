package com.example.interview_backend.domain.mypage.dto;

public record MySummaryResponse(
        long completedSessions, double avgTotalScore,Integer highestScore
) {
}
