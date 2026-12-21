package com.example.interview_backend.domain.questionsubmission.entity;

import com.example.interview_backend.common.entity.BaseTimeEntity;
import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.domain.category.Category;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.question.Question;
import com.example.interview_backend.domain.question.QuestionDifficulty;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Objects;

/**
 * 사용자가 건의한 면접 질문 (#79).
 * 관리자가 검토해 승인하면 내용을 다듬고 채점 기준을 붙여 {@link Question} 으로 만들고, 반려하면 사유를 남긴다.
 * 건의 자체는 질문 출제에 쓰이지 않는다.
 */
@Entity
@Table(name = "question_submissions",
        indexes = {
                @Index(name = "idx_question_submissions_status_created_at", columnList = "status, created_at"),
                @Index(name = "idx_question_submissions_member_id_created_at", columnList = "member_id, created_at")
        })
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class QuestionSubmission extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 제출자
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private QuestionDifficulty difficulty;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    // 제출자가 생각한 모범 답안 (선택)
    @Column(name = "model_answer", columnDefinition = "TEXT")
    private String modelAnswer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private QuestionSubmissionStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewer_id")
    private Member reviewer;

    private Instant reviewedAt;

    // 승인 메모 또는 반려 사유. 제출자에게 보인다
    @Column(length = 500)
    private String reviewComment;

    // 승인으로 만들어진 질문
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approved_question_id")
    private Question approvedQuestion;

    public static QuestionSubmission create(Member member, Category category, QuestionDifficulty difficulty,
                                            String content, String modelAnswer) {
        QuestionSubmission submission = new QuestionSubmission();
        submission.member = member;
        submission.category = category;
        submission.difficulty = difficulty;
        submission.content = content;
        submission.modelAnswer = modelAnswer;
        submission.status = QuestionSubmissionStatus.PENDING;
        return submission;
    }

    public void approve(Member reviewer, Question question, String comment, Instant now) {
        requirePending();
        this.status = QuestionSubmissionStatus.APPROVED;
        this.approvedQuestion = Objects.requireNonNull(question);
        markReviewed(reviewer, comment, now);
    }

    public void reject(Member reviewer, String reason, Instant now) {
        requirePending();
        this.status = QuestionSubmissionStatus.REJECTED;
        markReviewed(reviewer, reason, now);
    }

    /** 제출자가 검토 전에 취소한다. 본인 건의가 아니면 없는 건의처럼 다룬다 */
    public void cancel(Long memberId) {
        if (!isSubmittedBy(memberId)) {
            throw new BusinessException(ErrorCode.QUESTION_SUBMISSION_NOT_FOUND);
        }
        requirePending();
        this.status = QuestionSubmissionStatus.CANCELED;
    }

    public boolean isPending() {
        return status == QuestionSubmissionStatus.PENDING;
    }

    public boolean isSubmittedBy(Long memberId) {
        return member.getId().equals(memberId);
    }

    private void markReviewed(Member reviewer, String comment, Instant now) {
        this.reviewer = Objects.requireNonNull(reviewer);
        this.reviewComment = comment;
        this.reviewedAt = now;
    }

    private void requirePending() {
        if (status != QuestionSubmissionStatus.PENDING) {
            throw new BusinessException(ErrorCode.QUESTION_SUBMISSION_ALREADY_REVIEWED);
        }
    }
}
