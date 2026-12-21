package com.example.interview_backend.domain.question;

import jakarta.persistence.*;
import jakarta.validation.constraints.Pattern;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "question_criteria",
        uniqueConstraints = @UniqueConstraint(name = "uk_criteria_question_id_code",
        columnNames = {"question_id", "code"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class QuestionCriterion {

    private static final String KEY_POINT_PREFIX = "KP";
    private static final String MISCONCEPTION_PREFIX = "MC";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CriterionKind kind;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    private Integer weight;    // KEY_POINT만 사용, MISCONCEPTION은 null

    private Integer penalty;   // MISCONCEPTION만 사용, KEY_POINT는 null

    @Pattern(regexp = "^(KP|MC)[1-9]$")
    @Column(nullable = false, length = 10)
    private String code;

    static QuestionCriterion keyPoint(Question question, String code, String content, int weight) {
        validateCode(code, KEY_POINT_PREFIX);
        if (weight <= 0) {
            throw new IllegalArgumentException("핵심 포인트의 weight 는 1 이상이어야 합니다: " + weight);
        }
        return new QuestionCriterion(question, CriterionKind.KEY_POINT, code, content, weight, null);
    }

    static QuestionCriterion misconception(Question question, String code, String content, int penalty) {
        validateCode(code, MISCONCEPTION_PREFIX);
        if (penalty <= 0) {
            throw new IllegalArgumentException("오개념의 penalty 는 1 이상이어야 합니다: " + penalty);
        }
        return new QuestionCriterion(question, CriterionKind.MISCONCEPTION, code, content, null, penalty);
    }

    private QuestionCriterion(Question question, CriterionKind kind, String code, String content,
                              Integer weight, Integer penalty) {
        this.question = question;
        this.kind = kind;
        this.code = code;
        this.content = content;
        this.weight = weight;
        this.penalty = penalty;
    }

    private static void validateCode(String code, String prefix) {
        if (code == null || !code.matches("^" + prefix + "[1-9]$")) {
            throw new IllegalArgumentException("기준 코드는 " + prefix + "1~" + prefix + "9 형식이어야 합니다: " + code);
        }
    }
}
