package com.example.interview_backend.domain.mypage.dto;

public record InterviewAnswerDetailResponse(
        Long answerId,
        Integer questionOrder,
        Long questionId,
        String question,
        String modelAnswer,
        String myAnswer,
        Integer score,
        String judgements,
        AnswerAnalysis analysis,
        String strengths,
        String improvements
) {
}
