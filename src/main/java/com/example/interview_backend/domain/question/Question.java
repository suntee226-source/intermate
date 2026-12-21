package com.example.interview_backend.domain.question;

import com.example.interview_backend.domain.category.Category;
import jakarta.persistence.*;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;


@Entity
@Table(name = "questions",
        uniqueConstraints = @UniqueConstraint(name = "uk_questions_parent_question_id_follow_up_order",
                columnNames = {"parent_question_id", "follow_up_order"}),
        // 출제 후보 조회(findCandidateIds)의 WHERE 조건 전체. 조회 컬럼이 id 뿐이라 인덱스만으로 처리된다
        indexes = @Index(name = "idx_questions_candidate",
                columnList = "category_id, difficulty, type, is_active, parent_question_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private QuestionType type;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "model_answer", columnDefinition = "TEXT")
    private String modelAnswer;

    @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("kind ASC, code ASC")
    private List<QuestionCriterion> criteria = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private QuestionDifficulty difficulty;

    @Column(nullable = false)
    private boolean isActive;

    // 꼬리 질문이면 메인 질문, 메인 질문이면 null. 꼬리 질문은 메인 질문 아래 한 단계만 둔다
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_question_id")
    private Question parent;

    // 꼬리 질문만 사용 (1부터). 같은 조건에 맞는 꼬리 질문이 여럿이면 앞선 것을 출제한다
    private Integer followUpOrder;

    // 메인 답변에서 이 KP가 빠지면 출제한다. null이면 조건 없이 출제할 수 있는 꼬리 질문
    @Column(length = 10)
    private String triggerCriterionCode;

    // 면접 조회 시 질문마다 꼬리 질문 유무를 확인하므로 한 번에 모아 조회한다
    @OneToMany(mappedBy = "parent", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("followUpOrder ASC")
    @BatchSize(size = 20)
    private List<Question> followUps = new ArrayList<>();

    public static Question technical(Category category, String content, String modelAnswer, QuestionDifficulty difficulty) {
        Question question = new Question();
        question.category = category;
        question.type = QuestionType.TECHNICAL;
        question.content = content;
        question.modelAnswer = modelAnswer;
        question.difficulty = difficulty;
        question.isActive = false;
        return question;
    }

    /**
     * 꼬리 질문을 등록한다. 카테고리·유형·난이도는 메인 질문을 따르고, 새 질문처럼 검수 전(비활성) 상태로 만든다.
     *
     * @param triggerCriterionCode 메인 질문에 등록된 KP 코드. null이면 조건 없는 꼬리 질문
     */
    public Question addFollowUp(String content, String modelAnswer, String triggerCriterionCode) {
        if (isFollowUp()) {
            throw new IllegalArgumentException("꼬리 질문에는 꼬리 질문을 달 수 없습니다.");
        }
        if (triggerCriterionCode != null) {
            validateTrigger(triggerCriterionCode);
        }

        Question followUp = new Question();
        followUp.category = this.category;
        followUp.type = this.type;
        followUp.difficulty = this.difficulty;
        followUp.content = content;
        followUp.modelAnswer = modelAnswer;
        followUp.isActive = false;
        followUp.parent = this;
        followUp.followUpOrder = followUps.size() + 1;
        followUp.triggerCriterionCode = triggerCriterionCode;
        followUps.add(followUp);
        return followUp;
    }

    public boolean isFollowUp() {
        return parent != null;
    }

    private void validateTrigger(String code) {
        boolean isKeyPoint = criteria.stream()
                .anyMatch(c -> c.getKind() == CriterionKind.KEY_POINT && c.getCode().equals(code));
        if (!isKeyPoint) {
            throw new IllegalArgumentException("메인 질문에 등록된 핵심 포인트 코드만 조건으로 쓸 수 있습니다: " + code);
        }
        boolean duplicated = followUps.stream().anyMatch(f -> Objects.equals(f.triggerCriterionCode, code));
        if (duplicated) {
            throw new IllegalArgumentException("같은 조건의 꼬리 질문이 이미 있습니다: " + code);
        }
    }

    public QuestionCriterion addKeyPoint(String code, String content, int weight) {
        return addCriterion(QuestionCriterion.keyPoint(this, code, content, weight));
    }

    public QuestionCriterion addMisconception(String code, String content, int penalty) {
        return addCriterion(QuestionCriterion.misconception(this, code, content, penalty));
    }

    private QuestionCriterion addCriterion(QuestionCriterion criterion) {
        boolean duplicated = criteria.stream().anyMatch(c -> c.getCode().equals(criterion.getCode()));
        if (duplicated) {
            throw new IllegalArgumentException("이미 존재하는 기준 코드입니다: " + criterion.getCode());
        }
        criteria.add(criterion);
        return criterion;
    }

    public void activate() {
        this.isActive = true;
    }

    public void deactivate() {
        this.isActive = false;
    }
}
