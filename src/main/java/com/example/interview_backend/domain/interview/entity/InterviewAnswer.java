package com.example.interview_backend.domain.interview.entity;

import com.example.interview_backend.common.entity.BaseTimeEntity;
import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.domain.question.Question;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "interview_answers",
        uniqueConstraints = @UniqueConstraint(name = "uk_answers_session_id_question_order_follow_up_seq",
                columnNames = {"session_id", "question_order", "follow_up_seq"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InterviewAnswer extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    private InterviewSession session;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    // 꼬리 답변은 메인 답변의 순서를 물려받는다
    @Column(nullable = false)
    private int questionOrder;

    // 메인 답변 0, 꼬리 답변 1부터
    @Column(nullable = false)
    private int followUpSeq;

    // 꼬리 답변이면 메인 답변, 메인 답변이면 null
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_answer_id")
    private InterviewAnswer parentAnswer;

    @Column(columnDefinition = "TEXT")
    private String answerText;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AnswerStatus status;

    private Integer score;

    // 답변은 세션 시작 시 InterviewSession.start() 를 통해서만 만든다
    static InterviewAnswer create(InterviewSession session, Question question, int questionOrder) {
        InterviewAnswer answer = new InterviewAnswer();
        answer.session = session;
        answer.question = question;
        answer.questionOrder = questionOrder;
        answer.followUpSeq = 0;
        answer.status = AnswerStatus.PENDING;
        return answer;
    }

    // 꼬리 답변은 메인 답변 채점 후 InterviewSession.addFollowUp() 을 통해서만 만든다
    static InterviewAnswer createFollowUp(InterviewAnswer parentAnswer, Question followUp, int followUpSeq) {
        InterviewAnswer answer = create(parentAnswer.session, followUp, parentAnswer.questionOrder);
        answer.followUpSeq = followUpSeq;
        answer.parentAnswer = parentAnswer;
        return answer;
    }

    public boolean isFollowUp() {
        return parentAnswer != null;
    }

    /**
     * 메인 답변이고 질문에 활성 꼬리 질문이 있어서, 채점 결과에 따라 꼬리 질문이 출제될 수 있으면 true.
     * false인 답변은 다음 질문이 채점 결과와 상관없으므로 채점을 기다리지 않고 진행할 수 있다.
     */
    public boolean isFollowUpPossible() {
        return !isFollowUp() && question.getFollowUps().stream().anyMatch(Question::isActive);
    }

    public boolean isFollowUpOf(InterviewAnswer answer) {
        if (parentAnswer == null) {
            return false;
        }
        if (parentAnswer == answer) {
            return true;
        }
        return answer.getId() != null && answer.getId().equals(parentAnswer.getId());
    }

    public void submit(String answerText) {
        if (status != AnswerStatus.PENDING && status != AnswerStatus.FAILED) {
            throw new BusinessException(ErrorCode.ANSWER_ALREADY_SUBMITTED);
        }
        this.answerText = answerText;
        this.status = AnswerStatus.GRADING;
    }

    public void complete(int score) {
        requireGrading();
        this.score = score;
        this.status = AnswerStatus.COMPLETED;
    }

    public void fail() {
        requireGrading();
        this.status = AnswerStatus.FAILED;
    }

    private void requireGrading() {
        if (status != AnswerStatus.GRADING) {
            throw new IllegalStateException("채점 중인 답변이 아닙니다: " + status);
        }
    }
}
