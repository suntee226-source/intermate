package com.example.interview_backend.domain.interview.entity;

import com.example.interview_backend.common.entity.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "ai_feedbacks")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AiFeedback extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "answer_id", nullable = false, unique = true)
    private InterviewAnswer answer;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private String judgements;

    @Column(columnDefinition = "TEXT")
    private String strengths;

    @Column(columnDefinition = "TEXT")
    private String improvements;

    @Column(nullable = false)
    private boolean manipulationAttempt;

    @Column(nullable = false, length = 30)
    private String scoringPolicyVersion;

    @Column(nullable = false, length = 50)
    private String promptVersion;

    @Column(nullable = false, length = 100)
    private String model;

    public static AiFeedback create(InterviewAnswer answer, String judgements, String strengths, String improvements,
                                    boolean manipulationAttempt, String scoringPolicyVersion,
                                    String promptVersion, String model) {
        AiFeedback feedback = new AiFeedback();
        feedback.answer = answer;
        feedback.judgements = judgements;
        feedback.strengths = strengths;
        feedback.improvements = improvements;
        feedback.manipulationAttempt = manipulationAttempt;
        feedback.scoringPolicyVersion = scoringPolicyVersion;
        feedback.promptVersion = promptVersion;
        feedback.model = model;
        return feedback;
    }
}
