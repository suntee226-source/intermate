package com.example.interview_backend.domain.mypage.dto;

import java.time.Instant;

public record WeakQuestionResponse(
        Long answerId, Long questionId, String category,
        String question, String modelAnswer, String myAnswer,
        Integer score, String improvements, Instant answeredAt
) {
}
