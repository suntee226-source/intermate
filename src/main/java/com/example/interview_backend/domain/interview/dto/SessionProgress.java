package com.example.interview_backend.domain.interview.dto;

public record SessionProgress(Long sessionId, long totalQuestions, long answeredCount) {
}
