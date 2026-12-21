package com.example.interview_backend.domain.interview.dto;

import com.example.interview_backend.domain.interview.entity.AnswerStatus;
import com.example.interview_backend.domain.interview.entity.InterviewAnswer;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 답변의 채점 상태. 다음 화면(꼬리 질문 / 다음 질문)을 정하는 데 필요한 정보만 준다.
 * 피드백과 점수는 면접을 완료한 뒤 면접 조회·완료 응답에서만 보여준다.
 */
public record AnswerGradingResponse(
        Long answerId,
        @Schema(description = "PENDING: 답변 전, GRADING: 채점 중, COMPLETED: 채점 완료, FAILED: 채점 실패(다시 제출 가능)")
        AnswerStatus status,
        @Schema(description = "채점 결과에 따라 꼬리 질문이 출제될 수 있으면 true. "
                + "false면 채점을 기다리지 않고 바로 다음 질문으로 넘어가도 된다")
        boolean followUpPossible,
        @Schema(description = "이 답변 채점 후 출제된 꼬리 질문. 없으면 null. COMPLETED가 된 뒤에 확정된다")
        FollowUp followUp
) {

    public record FollowUp(
            @Schema(description = "꼬리 질문 답변 ID. 이 ID로 답변을 제출한다")
            Long answerId,
            @Schema(description = "꼬리 질문 내용")
            String question
    ) {
    }

    public static AnswerGradingResponse of(InterviewAnswer answer) {
        return of(answer, null);
    }

    public static AnswerGradingResponse of(InterviewAnswer answer, InterviewAnswer followUp) {
        return new AnswerGradingResponse(
                answer.getId(),
                answer.getStatus(),
                answer.isFollowUpPossible(),
                followUp == null ? null : new FollowUp(followUp.getId(), followUp.getQuestion().getContent()));
    }
}
