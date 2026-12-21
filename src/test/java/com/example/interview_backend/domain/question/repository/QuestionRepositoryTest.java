package com.example.interview_backend.domain.question.repository;

import com.example.interview_backend.config.JpaAuditingConfig;
import com.example.interview_backend.domain.category.Category;
import com.example.interview_backend.domain.question.CriterionKind;
import com.example.interview_backend.domain.question.Question;
import com.example.interview_backend.domain.question.QuestionCriterion;
import com.example.interview_backend.domain.question.QuestionDifficulty;
import com.example.interview_backend.support.MySqlTestcontainersConfig;
import jakarta.persistence.EntityManager;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@DataJpaTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({MySqlTestcontainersConfig.class, JpaAuditingConfig.class})
class QuestionRepositoryTest {

    @Autowired
    QuestionRepository questionRepository;

    @Autowired
    EntityManager em;

    Statistics statistics;
    Category category;

    @BeforeEach
    void setUp() {
        statistics = em.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        category = new Category("백엔드", null);
        em.persist(category);
    }

    @Test
    void 활성_질문은_채점_기준과_함께_쿼리_한_번으로_정렬되어_조회된다() {
        Question question = Question.technical(category, "JPA N+1 문제가 무엇이고 어떻게 해결하나요?",
                "지연 로딩된 연관 엔티티 접근 시 추가 쿼리가 N번 발생하며 fetch join 등으로 해결한다", QuestionDifficulty.INTERMEDIATE);
        // 일부러 정렬 순서와 다르게 추가한다
        question.addMisconception("MC1", "즉시 로딩(EAGER)으로 바꾸면 N+1 문제가 해결된다", 15);
        question.addKeyPoint("KP2", "해결책: fetch join, @EntityGraph, batch size 중 하나 이상과 그 원리", 40);
        question.addKeyPoint("KP1", "원인: 조회 1번 후 연관 데이터마다 추가 쿼리가 N번 발생한다", 40);
        question.addKeyPoint("KP3", "발생 상황: 목록 조회 후 각 항목의 연관 엔티티에 접근하는 예시", 20);
        question.activate();
        questionRepository.save(question);
        em.flush();
        em.clear();
        statistics.clear();

        Question found = questionRepository.findWithCriteriaById(question.getId()).orElseThrow();

        assertThat(found.getCriteria())
                .extracting(QuestionCriterion::getKind, QuestionCriterion::getCode,
                        QuestionCriterion::getWeight, QuestionCriterion::getPenalty)
                .containsExactly(
                        tuple(CriterionKind.KEY_POINT, "KP1", 40, null),
                        tuple(CriterionKind.KEY_POINT, "KP2", 40, null),
                        tuple(CriterionKind.KEY_POINT, "KP3", 20, null),
                        tuple(CriterionKind.MISCONCEPTION, "MC1", null, 15));
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void 비활성_질문은_조회되지_않는다() {
        Question question = Question.technical(category, "검수 전 질문", "요지", QuestionDifficulty.BEGINNER);
        question.addKeyPoint("KP1", "포인트", 100);
        questionRepository.save(question);
        em.flush();
        em.clear();

        Optional<Question> found = questionRepository.findWithCriteriaById(question.getId());

        assertThat(found).isEmpty();
    }
}
