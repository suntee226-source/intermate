package com.example.interview_backend.domain.interview.entity;

import com.example.interview_backend.common.entity.BaseTimeEntity;
import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.domain.category.Category;
import com.example.interview_backend.domain.grading.SessionScoreCalculator;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.question.Question;
import com.example.interview_backend.domain.question.QuestionDifficulty;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

@Entity
@Table(name = "interview_sessions",
        indexes = {
                @Index(name = "idx_sessions_member_id_created_at", columnList = "member_id, created_at"),
                @Index(name = "idx_sessions_member_id_status", columnList = "member_id, status")
        })
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InterviewSession extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private QuestionDifficulty difficulty;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SessionStatus status;

    private Integer totalScore;

    private Instant completedAt;

    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("questionOrder ASC, followUpSeq ASC")
    private List<InterviewAnswer> answers = new ArrayList<>();

    public static InterviewSession start(Member member, Category category, QuestionDifficulty difficulty,
                                         List<Question> questions) {
        validateQuestions(questions);

        InterviewSession session = new InterviewSession();
        session.member = member;
        session.category = category;
        session.difficulty = difficulty;
        session.status = SessionStatus.IN_PROGRESS;
        for (int i = 0; i < questions.size(); i++) {
            session.answers.add(InterviewAnswer.create(session, questions.get(i), i + 1));
        }
        return session;
    }

    public InterviewAnswer addFollowUp(InterviewAnswer parentAnswer, Question followUp) {
        requireInProgress();
        // 지연 로딩 프록시끼리는 == 비교가 맞지 않을 수 있어 컬렉션 포함 여부와 id로 비교한다
        if (!answers.contains(parentAnswer) || parentAnswer.isFollowUp()) {
            throw new IllegalArgumentException("이 면접의 메인 답변에만 꼬리 질문을 출제할 수 있습니다.");
        }
        if (parentAnswer.getStatus() != AnswerStatus.COMPLETED) {
            throw new IllegalStateException("채점이 끝난 답변에만 꼬리 질문을 출제할 수 있습니다: " + parentAnswer.getStatus());
        }
        if (!isSameQuestion(followUp.getParent(), parentAnswer.getQuestion()) || !followUp.isActive()) {
            throw new IllegalArgumentException("메인 질문에 등록된 활성 꼬리 질문만 출제할 수 있습니다.");
        }
        boolean alreadyAsked = answers.stream().anyMatch(a -> a.isFollowUpOf(parentAnswer));
        if (alreadyAsked) {
            throw new IllegalStateException("이미 꼬리 질문을 출제한 답변입니다.");
        }

        InterviewAnswer answer = InterviewAnswer.createFollowUp(parentAnswer, followUp, 1);
        // 조회 시 @OrderBy와 같은 순서가 되도록 메인 답변 바로 뒤에 넣는다
        answers.add(answers.indexOf(parentAnswer) + 1, answer);
        return answer;
    }

    /**
     * 면접을 끝낸다. 모든 답변이 채점됐으면 바로 총점을 계산해 COMPLETED가 되고,
     * 채점 중인 답변이 남았으면 GRADING이 되어 마지막 채점이 끝날 때 COMPLETED가 된다 ({@link #finishIfAllGraded}).
     * <p>
     * 채점 중이어도 꼬리 질문이 나올 수 있는 답변이 있으면 끝낼 수 없다. 끝내면 꼬리 질문을 건너뛰게 된다.
     * 답하지 않았거나 채점에 실패한 답변이 있어도 끝낼 수 없다.
     */
    public void complete(SessionScoreCalculator scoreCalculator) {
        requireInProgress();
        boolean finishable = answers.stream().allMatch(InterviewSession::isFinishable);
        if (!finishable) {
            throw new BusinessException(ErrorCode.GRADING_NOT_FINISHED);
        }
        this.status = SessionStatus.GRADING;
        this.completedAt = Instant.now();
        finishIfAllGraded(scoreCalculator);
    }

    /**
     * 면접이 GRADING이고 모든 답변 채점이 끝났으면 총점을 계산하고 COMPLETED로 바꾼다.
     *
     * @return 이번 호출로 COMPLETED가 됐으면 true
     */
    public boolean finishIfAllGraded(SessionScoreCalculator scoreCalculator) {
        if (status != SessionStatus.GRADING) {
            return false;
        }
        boolean allGraded = answers.stream().allMatch(a -> a.getStatus() == AnswerStatus.COMPLETED);
        if (!allGraded) {
            return false;
        }
        this.totalScore = scoreCalculator.calculate(answers);
        this.status = SessionStatus.COMPLETED;
        return true;
    }

    /**
     * 진행 중이면 모든 답변을 받는다. 면접을 끝내고 채점 중(GRADING)이면 채점에 실패한 답변을 다시 채점받을 수 있도록
     * FAILED인 답변만 받는다.
     */
    public void requireAcceptingSubmission(InterviewAnswer answer) {
        boolean accepting = status == SessionStatus.IN_PROGRESS
                || (status == SessionStatus.GRADING && answer.getStatus() == AnswerStatus.FAILED);
        if (!accepting) {
            throw new BusinessException(ErrorCode.SESSION_NOT_IN_PROGRESS);
        }
    }

    // 채점이 끝났거나, 채점 중이지만 꼬리 질문이 나올 수 없어 면접이 끝난 뒤 마저 채점해도 되는 답변
    private static boolean isFinishable(InterviewAnswer answer) {
        return answer.getStatus() == AnswerStatus.COMPLETED
                || (answer.getStatus() == AnswerStatus.GRADING && !answer.isFollowUpPossible());
    }

    public void abandon() {
        requireInProgress();
        this.status = SessionStatus.ABANDONED;
    }

    private void requireInProgress() {
        if (status != SessionStatus.IN_PROGRESS) {
            throw new BusinessException(ErrorCode.SESSION_NOT_IN_PROGRESS);
        }
    }

    private static boolean isSameQuestion(Question a, Question b) {
        if (a == null || b == null) {
            return false;
        }
        if (a == b) {
            return true;
        }
        return a.getId() != null && a.getId().equals(b.getId());
    }

    private static void validateQuestions(List<Question> questions) {
        if (questions == null || questions.isEmpty()) {
            throw new IllegalArgumentException("출제할 질문이 없습니다.");
        }
        if (new HashSet<>(questions).size() != questions.size()) {
            throw new IllegalArgumentException("같은 질문을 중복해서 출제할 수 없습니다.");
        }
        if (questions.stream().anyMatch(Question::isFollowUp)) {
            throw new IllegalArgumentException("꼬리 질문은 메인 질문으로 출제할 수 없습니다.");
        }
        if (questions.stream().anyMatch(q -> !q.isActive())) {
            throw new IllegalArgumentException("검수가 끝나지 않은(비활성) 질문은 출제할 수 없습니다.");
        }
    }
}
