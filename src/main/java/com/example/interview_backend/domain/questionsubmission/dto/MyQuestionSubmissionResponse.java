package com.example.interview_backend.domain.questionsubmission.dto;

import com.example.interview_backend.domain.question.QuestionDifficulty;
import com.example.interview_backend.domain.questionsubmission.entity.QuestionSubmission;
import com.example.interview_backend.domain.questionsubmission.entity.QuestionSubmissionStatus;

import java.time.Instant;

public record MyQuestionSubmissionResponse(
        Long id,
        Long categoryId,
        String categoryName,
        QuestionDifficulty difficulty,
        String content,
        String modelAnswer,
        QuestionSubmissionStatus status,
        String reviewComment,
        Instant createdAt,
        Instant reviewedAt
) {
    public static MyQuestionSubmissionResponse from(QuestionSubmission submission) {
        return new MyQuestionSubmissionResponse(
                submission.getId(),
                submission.getCategory().getId(),
                submission.getCategory().getName(),
                submission.getDifficulty(),
                submission.getContent(),
                submission.getModelAnswer(),
                submission.getStatus(),
                submission.getReviewComment(),
                submission.getCreatedAt(),
                submission.getReviewedAt());
    }
}
