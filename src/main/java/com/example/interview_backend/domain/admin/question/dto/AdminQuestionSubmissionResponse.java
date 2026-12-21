package com.example.interview_backend.domain.admin.question.dto;

import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.question.Question;
import com.example.interview_backend.domain.question.QuestionDifficulty;
import com.example.interview_backend.domain.questionsubmission.entity.QuestionSubmission;
import com.example.interview_backend.domain.questionsubmission.entity.QuestionSubmissionStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

public record AdminQuestionSubmissionResponse(
        Long id,
        Long submitterId,
        String submitterNickname,
        String submitterNicknameTag,
        String submitterEmail,
        Long categoryId,
        String categoryName,
        QuestionDifficulty difficulty,
        String content,
        String modelAnswer,
        QuestionSubmissionStatus status,
        Long reviewerId,
        String reviewerNickname,
        String reviewerNicknameTag,
        String reviewComment,
        Instant reviewedAt,
        @Schema(description = "승인으로 만들어진 질문 id. 승인 전이면 null")
        Long approvedQuestionId,
        Instant createdAt
) {
    public static AdminQuestionSubmissionResponse from(QuestionSubmission submission) {
        Member submitter = submission.getMember();
        Member reviewer = submission.getReviewer();
        Question approved = submission.getApprovedQuestion();
        return new AdminQuestionSubmissionResponse(
                submission.getId(),
                submitter.getId(),
                submitter.getNickname(),
                submitter.getNicknameTag(),
                submitter.getEmail(),
                submission.getCategory().getId(),
                submission.getCategory().getName(),
                submission.getDifficulty(),
                submission.getContent(),
                submission.getModelAnswer(),
                submission.getStatus(),
                reviewer == null ? null : reviewer.getId(),
                reviewer == null ? null : reviewer.getNickname(),
                reviewer == null ? null : reviewer.getNicknameTag(),
                submission.getReviewComment(),
                submission.getReviewedAt(),
                approved == null ? null : approved.getId(),
                submission.getCreatedAt());
    }
}
