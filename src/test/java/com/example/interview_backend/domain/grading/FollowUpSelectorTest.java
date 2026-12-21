package com.example.interview_backend.domain.grading;

import com.example.interview_backend.domain.category.Category;
import com.example.interview_backend.domain.grading.dto.KeyPointJudgement;
import com.example.interview_backend.domain.question.Question;
import com.example.interview_backend.domain.question.QuestionDifficulty;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FollowUpSelectorTest {

    private Question main;

    @BeforeEach
    void setUp() {
        main = Question.technical(new Category("백엔드", null), "메인", "요지", QuestionDifficulty.BEGINNER);
        main.addKeyPoint("KP1", "포인트1", 40);
        main.addKeyPoint("KP2", "포인트2", 30);
        main.addKeyPoint("KP3", "포인트3", 30);
    }

    private Question followUp(String trigger) {
        Question followUp = main.addFollowUp("꼬리 " + trigger, "요지", trigger);
        followUp.activate();
        return followUp;
    }

    private static List<KeyPointJudgement> judgements(Coverage kp1, Coverage kp2, Coverage kp3) {
        return List.of(
                new KeyPointJudgement("KP1", kp1, "근거"),
                new KeyPointJudgement("KP2", kp2, "근거"),
                new KeyPointJudgement("KP3", kp3, "근거"));
    }

    @Test
    void NONE인_KP의_꼬리_질문을_PARTIAL보다_먼저_고른다() {
        followUp("KP1");
        Question none = followUp("KP2");
        followUp(null);

        assertThat(FollowUpSelector.select(main.getFollowUps(),
                judgements(Coverage.PARTIAL, Coverage.NONE, Coverage.FULL)))
                .containsSame(none);
    }

    @Test
    void NONE이_없으면_PARTIAL인_KP의_꼬리_질문을_고른다() {
        followUp("KP1");
        Question partial = followUp("KP2");
        followUp(null);

        assertThat(FollowUpSelector.select(main.getFollowUps(),
                judgements(Coverage.FULL, Coverage.PARTIAL, Coverage.FULL)))
                .containsSame(partial);
    }

    @Test
    void 같은_단계에_여럿이면_등록_순서가_앞선_것을_고른다() {
        Question first = followUp("KP3");
        followUp("KP1");

        assertThat(FollowUpSelector.select(main.getFollowUps(),
                judgements(Coverage.NONE, Coverage.FULL, Coverage.NONE)))
                .containsSame(first);
    }

    @Test
    void 빠진_KP에_맞는_꼬리_질문이_없으면_조건_없는_꼬리_질문을_고른다() {
        followUp("KP1");
        Question unconditional = followUp(null);

        assertThat(FollowUpSelector.select(main.getFollowUps(),
                judgements(Coverage.FULL, Coverage.NONE, Coverage.FULL)))
                .containsSame(unconditional);
    }

    @Test
    void 고를_꼬리_질문이_없으면_비어_있다() {
        followUp("KP1");

        assertThat(FollowUpSelector.select(main.getFollowUps(),
                judgements(Coverage.FULL, Coverage.FULL, Coverage.FULL)))
                .isEmpty();
        assertThat(FollowUpSelector.select(List.of(), judgements(Coverage.NONE, Coverage.NONE, Coverage.NONE)))
                .isEmpty();
    }

    @Test
    void 비활성_꼬리_질문은_고르지_않는다() {
        main.addFollowUp("검수 전", "요지", "KP1");   // 비활성
        Question unconditional = followUp(null);

        assertThat(FollowUpSelector.select(main.getFollowUps(),
                judgements(Coverage.NONE, Coverage.FULL, Coverage.FULL)))
                .containsSame(unconditional);
    }
}
