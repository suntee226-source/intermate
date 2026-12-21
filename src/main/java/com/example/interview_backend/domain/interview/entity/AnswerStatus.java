package com.example.interview_backend.domain.interview.entity;

public enum AnswerStatus {
    PENDING,    // 출제됨, 답변 전
    GRADING,    // 답변 제출, AI 채점 중
    COMPLETED,  // 채점 완료
    FAILED      // 채점 실패 (재시도 가능)
}
