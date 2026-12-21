package com.example.interview_backend.domain.interview.entity;

public enum SessionStatus {
    IN_PROGRESS,  // 면접 진행 중
    GRADING,      // 면접은 끝났고 남은 답변을 채점 중. 모두 채점되면 COMPLETED가 된다
    COMPLETED,    // 모든 답변 채점 완료, 총점 확정
    ABANDONED     // 중간에 그만둠
}
