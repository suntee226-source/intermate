package com.example.interview_backend.domain.category.service;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.config.JpaAuditingConfig;
import com.example.interview_backend.domain.category.Category;
import com.example.interview_backend.domain.category.dto.CategoryResponse;
import com.example.interview_backend.domain.question.Question;
import com.example.interview_backend.domain.question.QuestionDifficulty;
import com.example.interview_backend.support.MySqlTestcontainersConfig;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({MySqlTestcontainersConfig.class, JpaAuditingConfig.class, CategoryService.class})
class CategoryServiceTest {

    @Autowired
    CategoryService categoryService;

    @Autowired
    EntityManager em;

    private Category backend;
    private Category spring;
    private Category jpa;
    private Category frontend;

    @BeforeEach
    void setUp() {
        backend = new Category("백엔드", null);
        spring = new Category("스프링", backend);
        jpa = new Category("JPA", spring);
        frontend = new Category("프론트엔드", null);
        List.of(backend, spring, jpa, frontend).forEach(em::persist);
        em.flush();
        em.clear();
    }

    @Test
    void 카테고리를_상위에서_하위로_트리로_조회한다() {
        List<CategoryResponse> tree = categoryService.getTree();

        assertThat(tree).extracting(CategoryResponse::name).containsExactly("백엔드", "프론트엔드");
        CategoryResponse backendNode = tree.getFirst();
        assertThat(backendNode.children()).extracting(CategoryResponse::name).containsExactly("스프링");
        assertThat(backendNode.children().getFirst().children()).extracting(CategoryResponse::name)
                .containsExactly("JPA");
        assertThat(tree.get(1).children()).isEmpty();
    }

    @Test
    void 난이도별_출제_가능한_질문_수는_하위_카테고리를_포함하고_비활성_꼬리_다른_난이도는_세지_않는다() {
        Category backendRef = em.find(Category.class, backend.getId());
        Category springRef = em.find(Category.class, spring.getId());
        Category jpaRef = em.find(Category.class, jpa.getId());
        persistActive(backendRef, "백엔드 초급", QuestionDifficulty.BEGINNER);
        Question springMain = persistActive(springRef, "스프링 초급", QuestionDifficulty.BEGINNER);
        persistActive(jpaRef, "JPA 초급", QuestionDifficulty.BEGINNER);
        persistActive(jpaRef, "JPA 중급", QuestionDifficulty.INTERMEDIATE);
        // 세지 않는 질문: 비활성 질문, 꼬리 질문
        Question inactive = Question.technical(jpaRef, "검수 전", "요지", QuestionDifficulty.BEGINNER);
        inactive.addKeyPoint("KP1", "포인트", 100);
        em.persist(inactive);
        Question followUp = springMain.addFollowUp("꼬리", "요지", null);
        followUp.addKeyPoint("KP1", "포인트", 100);
        followUp.activate();
        em.flush();
        em.clear();

        List<CategoryResponse> tree = categoryService.getTree();

        CategoryResponse backendNode = tree.getFirst();
        CategoryResponse springNode = backendNode.children().getFirst();
        CategoryResponse jpaNode = springNode.children().getFirst();
        assertThat(jpaNode.questionCounts()).containsExactly(
                entry(QuestionDifficulty.BEGINNER, 1), entry(QuestionDifficulty.INTERMEDIATE, 1),
                entry(QuestionDifficulty.ADVANCED, 0));
        assertThat(springNode.questionCounts()).containsExactly(
                entry(QuestionDifficulty.BEGINNER, 2), entry(QuestionDifficulty.INTERMEDIATE, 1),
                entry(QuestionDifficulty.ADVANCED, 0));
        assertThat(backendNode.questionCounts()).containsExactly(
                entry(QuestionDifficulty.BEGINNER, 3), entry(QuestionDifficulty.INTERMEDIATE, 1),
                entry(QuestionDifficulty.ADVANCED, 0));
        assertThat(tree.get(1).questionCounts()).containsExactly(
                entry(QuestionDifficulty.BEGINNER, 0), entry(QuestionDifficulty.INTERMEDIATE, 0),
                entry(QuestionDifficulty.ADVANCED, 0));
    }

    private Question persistActive(Category category, String content, QuestionDifficulty difficulty) {
        Question question = Question.technical(category, content, "요지", difficulty);
        question.addKeyPoint("KP1", "포인트", 100);
        question.activate();
        em.persist(question);
        return question;
    }

    @Test
    void 카테고리와_모든_하위_카테고리의_ID를_구한다() {
        assertThat(categoryService.getSelfAndDescendantIds(backend.getId()))
                .containsExactlyInAnyOrder(backend.getId(), spring.getId(), jpa.getId());
        assertThat(categoryService.getSelfAndDescendantIds(spring.getId()))
                .containsExactlyInAnyOrder(spring.getId(), jpa.getId());
        assertThat(categoryService.getSelfAndDescendantIds(frontend.getId()))
                .containsExactly(frontend.getId());
    }

    @Test
    void 없는_카테고리면_404() {
        assertThatThrownBy(() -> categoryService.getSelfAndDescendantIds(-1L))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.CATEGORY_NOT_FOUND);
    }
}
