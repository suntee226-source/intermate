package com.example.interview_backend.domain.interview.dto;

import com.example.interview_backend.domain.interview.entity.InterviewSession;
import com.example.interview_backend.domain.interview.entity.SessionStatus;
import com.example.interview_backend.domain.question.QuestionDifficulty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

public record MySessionResponse(
        Long sessionId,
        @Schema(description = "IN_PROGRESS: 진행 중, GRADING: 면접은 끝났고 남은 답변 채점 중(끝나면 COMPLETED), "
                + "COMPLETED: 완료, ABANDONED: 중단")
        SessionStatus status,
        SessionResponse.CategorySummary category,
        QuestionDifficulty difficulty,
        @Schema(description = "면접 총점 0~100. COMPLETED일 때만 값이 있다")
        Integer totalScore,
        @Schema(description = "면접 시작 시각")
        Instant startedAt,
        @Schema(description = "완료 시각. COMPLETED일 때만 값이 있다")
        Instant completedAt,
        @Schema(description = "메인 질문 수. 꼬리 질문은 세지 않는다")
        int totalQuestions,
        @Schema(description = "채점까지 끝난 메인 질문 수. 꼬리 질문은 세지 않는다")
        int answeredCount
) {

    public static MySessionResponse of(InterviewSession session, int totalQuestions, int answeredCount) {
        boolean completed = session.getStatus() == SessionStatus.COMPLETED;
        return new MySessionResponse(
                session.getId(),
                session.getStatus(),
                new SessionResponse.CategorySummary(session.getCategory().getId(), session.getCategory().getName()),
                session.getDifficulty(),
                completed ? session.getTotalScore() : null,
                session.getCreatedAt(),
                completed ? session.getCompletedAt() : null,
                totalQuestions,
                answeredCount);
    }
}
