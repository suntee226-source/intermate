package com.example.interview_backend.domain.questionsubmission.entity;

public enum QuestionSubmissionStatus {
    PENDING,    // 관리자 검토 대기
    APPROVED,   // 승인되어 questions 에 반영됨
    REJECTED,   // 반려됨 (reviewComment 에 사유)
    CANCELED    // 검토 전에 제출자가 취소함
}
