package com.example.interview_backend.domain.mypage.dto;

import java.time.Instant;
import java.util.List;

/**
 * 같은 카테고리의 완료된 면접 두 개를 비교한 결과.
 * 점수 차이는 모두 target - base 이다 (양수면 target이 더 높다).
 *
 * @param questions 메인 질문 순서대로, 각 메인 질문 바로 뒤에 그 꼬리 질문을 둔다.
 *                  한쪽 면접에만 있는 질문은 다른 쪽 answer가 null이다.
 */
public record InterviewCompareResponse(
        Long categoryId,
        String categoryName,
        InterviewSummary base,
        InterviewSummary target,
        Integer totalScoreDiff,
        List<QuestionComparison> questions
) {

    public record InterviewSummary(
            Long interviewId,
            String difficulty,
            Integer totalScore,
            Instant completedAt
    ) {
    }

    /**
     * @param parentQuestionId 꼬리 질문이면 메인 질문 id, 메인 질문이면 null
     * @param scoreDiff        두 면접 모두 답한 질문이면 target - base, 아니면 null
     */
    public record QuestionComparison(
            Long questionId,
            String question,
            boolean followUp,
            Long parentQuestionId,
            AnswerSnapshot base,
            AnswerSnapshot target,
            Integer scoreDiff
    ) {
    }

    public record AnswerSnapshot(
            Long answerId,
            Integer questionOrder,
            String answerText,
            Integer score,
            String strengths,
            String improvements
    ) {
    }
}
