package com.example.interview_backend.domain.question;

import com.example.interview_backend.domain.category.Category;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QuestionTest {

    private final Question question = Question.technical(new Category("백엔드", null), "질문", "요지",
            QuestionDifficulty.BEGINNER);

    @Test
    void 새_질문은_검수_전이라_비활성이다() {
        assertThat(question.isActive()).isFalse();
        assertThat(question.getType()).isEqualTo(QuestionType.TECHNICAL);
    }

    @Test
    void 핵심_포인트는_weight만_오개념은_penalty만_가진다() {
        QuestionCriterion keyPoint = question.addKeyPoint("KP1", "포인트", 60);
        QuestionCriterion misconception = question.addMisconception("MC1", "오개념", 10);

        assertThat(keyPoint.getWeight()).isEqualTo(60);
        assertThat(keyPoint.getPenalty()).isNull();
        assertThat(misconception.getWeight()).isNull();
        assertThat(misconception.getPenalty()).isEqualTo(10);
    }

    @Test
    void 종류와_맞지_않거나_형식이_틀린_코드는_거부한다() {
        assertThatThrownBy(() -> question.addKeyPoint("MC1", "포인트", 10)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> question.addKeyPoint("KP10", "포인트", 10)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> question.addKeyPoint("KP01", "포인트", 10)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> question.addMisconception("KP1", "오개념", 10)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void weight와_penalty는_1_이상이어야_한다() {
        assertThatThrownBy(() -> question.addKeyPoint("KP1", "포인트", 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> question.addMisconception("MC1", "오개념", 0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 꼬리_질문은_메인_질문의_분류를_따르고_검수_전_상태로_순서대로_등록된다() {
        question.addKeyPoint("KP1", "포인트1", 50);
        question.addKeyPoint("KP2", "포인트2", 50);

        Question first = question.addFollowUp("꼬리1", "요지1", "KP2");
        Question second = question.addFollowUp("꼬리2", "요지2", null);

        assertThat(question.getFollowUps()).containsExactly(first, second);
        assertThat(first.getParent()).isSameAs(question);
        assertThat(first.isFollowUp()).isTrue();
        assertThat(question.isFollowUp()).isFalse();
        assertThat(first.getFollowUpOrder()).isEqualTo(1);
        assertThat(second.getFollowUpOrder()).isEqualTo(2);
        assertThat(first.getTriggerCriterionCode()).isEqualTo("KP2");
        assertThat(second.getTriggerCriterionCode()).isNull();
        assertThat(first.getCategory()).isSameAs(question.getCategory());
        assertThat(first.getDifficulty()).isEqualTo(question.getDifficulty());
        assertThat(first.getType()).isEqualTo(question.getType());
        assertThat(first.isActive()).isFalse();
    }

    @Test
    void 꼬리_질문에는_꼬리_질문을_달_수_없다() {
        Question followUp = question.addFollowUp("꼬리", "요지", null);

        assertThatThrownBy(() -> followUp.addFollowUp("꼬리의 꼬리", "요지", null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 꼬리_질문의_조건은_메인_질문에_등록된_KP_코드만_허용한다() {
        question.addKeyPoint("KP1", "포인트", 50);
        question.addMisconception("MC1", "오개념", 10);

        assertThatThrownBy(() -> question.addFollowUp("꼬리", "요지", "KP2"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> question.addFollowUp("꼬리", "요지", "MC1"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(question.getFollowUps()).isEmpty();
    }

    @Test
    void 같은_조건의_꼬리_질문은_중복_등록할_수_없다() {
        question.addKeyPoint("KP1", "포인트", 50);
        question.addFollowUp("꼬리1", "요지", "KP1");
        question.addFollowUp("조건 없음1", "요지", null);

        assertThatThrownBy(() -> question.addFollowUp("꼬리2", "요지", "KP1"))
                .isInstanceOf(IllegalArgumentException.class);
        // 조건 없는 꼬리 질문은 여러 개 둘 수 있다 (앞선 것이 출제된다)
        question.addFollowUp("조건 없음2", "요지", null);
        assertThat(question.getFollowUps()).hasSize(3);
    }

    @Test
    void 같은_질문에_중복_코드는_추가할_수_없다() {
        question.addKeyPoint("KP1", "포인트", 50);

        assertThatThrownBy(() -> question.addKeyPoint("KP1", "다른 포인트", 50))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
