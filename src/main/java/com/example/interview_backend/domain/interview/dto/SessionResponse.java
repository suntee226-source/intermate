package com.example.interview_backend.domain.interview.dto;

import com.example.interview_backend.domain.interview.entity.AiFeedback;
import com.example.interview_backend.domain.interview.entity.AnswerStatus;
import com.example.interview_backend.domain.interview.entity.InterviewAnswer;
import com.example.interview_backend.domain.interview.entity.InterviewSession;
import com.example.interview_backend.domain.interview.entity.SessionStatus;
import com.example.interview_backend.domain.question.QuestionDifficulty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * 면접 진행 상황과 결과. 질문별 점수는 세션 총점 계산에만 쓰고 노출하지 않는다.
 * 부족한 점은 질문별 피드백(잘한 점·보완할 점)으로 알리되, 피드백과 총점은 면접을 완료한 뒤에만 보여준다.
 */
public record SessionResponse(
        Long sessionId,
        @Schema(description = "IN_PROGRESS: 진행 중, GRADING: 면접은 끝났고 남은 답변 채점 중(끝나면 COMPLETED), "
                + "COMPLETED: 완료, ABANDONED: 중단")
        SessionStatus status,
        CategorySummary category,
        QuestionDifficulty difficulty,
        @Schema(description = "면접 총점 0~100. COMPLETED일 때만 값이 있다")
        Integer totalScore,
        @Schema(description = "완료 시각. COMPLETED일 때만 값이 있다")
        Instant completedAt,
        @Schema(description = "출제 순서대로. 꼬리 질문은 메인 질문 바로 뒤에 온다")
        List<AnswerItem> answers
) {

    public record CategorySummary(Long id, String name) {
    }

    public record AnswerItem(
            @Schema(description = "답변 ID. 답변 제출·채점 결과 조회에 쓴다")
            Long answerId,
            int questionOrder,
            @Schema(description = "꼬리 질문이면 true")
            boolean followUp,
            String question,
            @Schema(description = "제출한 답변. 제출 전이면 null")
            String answerText,
            @Schema(description = "PENDING: 답변 전, GRADING: 채점 중, COMPLETED: 채점 완료, FAILED: 채점 실패(다시 제출 가능)")
            AnswerStatus status,
            @Schema(description = "채점 결과에 따라 꼬리 질문이 출제될 수 있으면 true. "
                    + "false인 답변은 채점(GRADING)이 끝나기를 기다리지 않고 다음 질문으로 넘어가도 된다")
            boolean followUpPossible,
            @Schema(description = "잘한 점. 면접이 COMPLETED일 때만 값이 있다")
            List<String> strengths,
            @Schema(description = "보완할 점. 면접이 COMPLETED일 때만 값이 있다")
            List<String> improvements
    ) {
        static AnswerItem of(InterviewAnswer answer, AiFeedback feedback) {
            return new AnswerItem(
                    answer.getId(),
                    answer.getQuestionOrder(),
                    answer.isFollowUp(),
                    answer.getQuestion().getContent(),
                    answer.getAnswerText(),
                    answer.getStatus(),
                    answer.isFollowUpPossible(),
                    feedback == null ? List.of() : FeedbackLines.split(feedback.getStrengths()),
                    feedback == null ? List.of() : FeedbackLines.split(feedback.getImprovements()));
        }
    }

    public static SessionResponse of(InterviewSession session, Map<Long, AiFeedback> feedbackByAnswerId) {
        boolean completed = session.getStatus() == SessionStatus.COMPLETED;
        // 진행 중에는 피드백을 보여주지 않는다. 피드백을 넘기지 않으면 빈 목록이 된다
        Map<Long, AiFeedback> visibleFeedback = completed ? feedbackByAnswerId : Map.of();
        return new SessionResponse(
                session.getId(),
                session.getStatus(),
                new CategorySummary(session.getCategory().getId(), session.getCategory().getName()),
                session.getDifficulty(),
                completed ? session.getTotalScore() : null,
                completed ? session.getCompletedAt() : null,
                session.getAnswers().stream()
                        .map(a -> AnswerItem.of(a, visibleFeedback.get(a.getId())))
                        .toList());
    }
}
