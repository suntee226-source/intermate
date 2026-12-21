package com.example.interview_backend.domain.questionsubmission.entity;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.domain.category.Category;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.question.Question;
import com.example.interview_backend.domain.question.QuestionDifficulty;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QuestionSubmissionTest {

    private static final Instant NOW = Instant.parse("2026-12-19T00:00:00Z");

    Member submitter;
    Member admin;
    Category category;
    QuestionSubmission submission;

    @BeforeEach
    void setUp() {
        submitter = member(1L);
        admin = member(2L);
        category = new Category("네트워크", null);
        submission = QuestionSubmission.create(submitter, category, QuestionDifficulty.BEGINNER,
                "TCP와 UDP의 차이는?", null);
    }

    @Test
    void 제출하면_검토_대기_상태다() {
        assertThat(submission.getStatus()).isEqualTo(QuestionSubmissionStatus.PENDING);
        assertThat(submission.isPending()).isTrue();
    }

    @Test
    void 승인하면_반영된_질문과_검토자를_기록한다() {
        Question question = Question.technical(category, "TCP와 UDP의 차이", null, QuestionDifficulty.BEGINNER);

        submission.approve(admin, question, "좋은 질문이에요", NOW);

        assertThat(submission.getStatus()).isEqualTo(QuestionSubmissionStatus.APPROVED);
        assertThat(submission.getApprovedQuestion()).isSameAs(question);
        assertThat(submission.getReviewer()).isSameAs(admin);
        assertThat(submission.getReviewComment()).isEqualTo("좋은 질문이에요");
        assertThat(submission.getReviewedAt()).isEqualTo(NOW);
    }

    @Test
    void 반려하면_사유를_남긴다() {
        submission.reject(admin, "이미 같은 질문이 있습니다", NOW);

        assertThat(submission.getStatus()).isEqualTo(QuestionSubmissionStatus.REJECTED);
        assertThat(submission.getReviewComment()).isEqualTo("이미 같은 질문이 있습니다");
        assertThat(submission.getApprovedQuestion()).isNull();
    }

    @Test
    void 이미_처리된_건의는_다시_처리할_수_없다() {
        submission.reject(admin, "중복", NOW);

        assertThatThrownBy(() -> submission.reject(admin, "중복", NOW))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.QUESTION_SUBMISSION_ALREADY_REVIEWED);
        assertThatThrownBy(() -> submission.cancel(submitter.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.QUESTION_SUBMISSION_ALREADY_REVIEWED);
    }

    @Test
    void 제출자는_검토_전에_취소할_수_있다() {
        submission.cancel(submitter.getId());

        assertThat(submission.getStatus()).isEqualTo(QuestionSubmissionStatus.CANCELED);
    }

    @Test
    void 다른_회원의_건의는_취소할_수_없고_없는_건의처럼_다룬다() {
        assertThatThrownBy(() -> submission.cancel(admin.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.QUESTION_SUBMISSION_NOT_FOUND);
        assertThat(submission.isPending()).isTrue();
    }

    private static Member member(Long id) {
        Member member = Member.createLocal("m" + id + "@test.com", "hash", "회원" + id, "0001", NOW);
        ReflectionTestUtils.setField(member, "id", id);
        return member;
    }
}
