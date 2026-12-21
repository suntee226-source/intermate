package com.example.interview_backend.domain.interview.entity;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.domain.category.Category;
import com.example.interview_backend.domain.grading.ScoringProperties;
import com.example.interview_backend.domain.grading.SessionScoreCalculator;
import com.example.interview_backend.domain.question.Question;
import com.example.interview_backend.domain.question.QuestionDifficulty;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

class InterviewSessionTest {

    private final Category category = new Category("백엔드", null);
    private final SessionScoreCalculator scoreCalculator = new SessionScoreCalculator(new ScoringProperties());

    @Test
    void 세션을_시작하면_출제_순서대로_PENDING_답변이_만들어진다() {
        Question first = activeQuestion("첫 번째 질문");
        Question second = activeQuestion("두 번째 질문");

        InterviewSession session = start(List.of(first, second));

        assertThat(session.getStatus()).isEqualTo(SessionStatus.IN_PROGRESS);
        assertThat(session.getAnswers())
                .extracting(InterviewAnswer::getQuestion, InterviewAnswer::getQuestionOrder, InterviewAnswer::getStatus)
                .containsExactly(
                        tuple(first, 1, AnswerStatus.PENDING),
                        tuple(second, 2, AnswerStatus.PENDING));
        assertThat(session.getAnswers()).allMatch(a -> a.getSession() == session);
    }

    @Test
    void 질문이_없거나_중복되거나_비활성이면_세션을_시작할_수_없다() {
        Question question = activeQuestion("질문");
        Question inactive = Question.technical(category, "검수 전", "요지", QuestionDifficulty.BEGINNER);

        assertThatThrownBy(() -> start(List.of())).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> start(List.of(question, question))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> start(List.of(question, inactive))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 모든_답변이_채점되면_총점과_함께_완료된다() {
        InterviewSession session = start(List.of(activeQuestion("질문1"), activeQuestion("질문2")));
        session.getAnswers().forEach(a -> {
            a.submit("답변");
            a.complete(70);
        });

        session.complete(scoreCalculator);

        assertThat(session.getStatus()).isEqualTo(SessionStatus.COMPLETED);
        assertThat(session.getTotalScore()).isEqualTo(70);
        assertThat(session.getCompletedAt()).isNotNull();
    }

    @Test
    void 채점이_끝나지_않은_답변이_있으면_완료할_수_없다() {
        InterviewSession session = start(List.of(activeQuestion("질문1"), activeQuestion("질문2")));
        InterviewAnswer first = session.getAnswers().getFirst();
        first.submit("답변");
        first.complete(80);

        assertThatThrownBy(() -> session.complete(scoreCalculator))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.GRADING_NOT_FINISHED);
    }

    @Test
    void 진행_중인_세션만_중단할_수_있다() {
        InterviewSession session = start(List.of(activeQuestion("질문")));

        session.abandon();

        assertThat(session.getStatus()).isEqualTo(SessionStatus.ABANDONED);
        assertThatThrownBy(session::abandon)
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.SESSION_NOT_IN_PROGRESS);
        assertThatThrownBy(() -> session.complete(scoreCalculator))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.SESSION_NOT_IN_PROGRESS);
    }

    @Test
    void 꼬리_질문은_메인_질문으로_출제할_수_없다() {
        Question main = activeQuestion("메인");
        Question followUp = main.addFollowUp("꼬리", "요지", null);
        followUp.activate();

        assertThatThrownBy(() -> start(List.of(followUp))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 채점된_메인_답변_바로_뒤에_꼬리_답변이_PENDING으로_추가된다() {
        Question first = activeQuestion("질문1");
        Question followUpQuestion = first.addFollowUp("꼬리", "요지", null);
        followUpQuestion.activate();
        Question second = activeQuestion("질문2");
        InterviewSession session = start(List.of(first, second));
        InterviewAnswer parent = graded(session.getAnswers().getFirst());

        InterviewAnswer followUp = session.addFollowUp(parent, followUpQuestion);

        assertThat(followUp.isFollowUp()).isTrue();
        assertThat(followUp.getParentAnswer()).isSameAs(parent);
        assertThat(followUp.getSession()).isSameAs(session);
        assertThat(session.getAnswers())
                .extracting(InterviewAnswer::getQuestion, InterviewAnswer::getQuestionOrder,
                        InterviewAnswer::getFollowUpSeq, InterviewAnswer::getStatus)
                .containsExactly(
                        tuple(first, 1, 0, AnswerStatus.COMPLETED),
                        tuple(followUpQuestion, 1, 1, AnswerStatus.PENDING),
                        tuple(second, 2, 0, AnswerStatus.PENDING));
    }

    @Test
    void 꼬리_질문은_채점이_끝난_메인_답변에_한_번만_출제한다() {
        Question main = activeQuestion("메인");
        Question followUpQuestion = main.addFollowUp("꼬리", "요지", null);
        followUpQuestion.activate();
        Question other = main.addFollowUp("꼬리2", "요지", null);
        other.activate();
        InterviewSession session = start(List.of(main));
        InterviewAnswer parent = session.getAnswers().getFirst();

        assertThatThrownBy(() -> session.addFollowUp(parent, followUpQuestion))   // PENDING
                .isInstanceOf(IllegalStateException.class);

        graded(parent);
        InterviewAnswer followUp = session.addFollowUp(parent, followUpQuestion);

        assertThatThrownBy(() -> session.addFollowUp(parent, other))
                .isInstanceOf(IllegalStateException.class);
        graded(followUp);
        assertThatThrownBy(() -> session.addFollowUp(followUp, followUpQuestion))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 메인_질문에_등록된_활성_꼬리_질문만_출제한다() {
        Question main = activeQuestion("메인");
        Question inactive = main.addFollowUp("검수 전", "요지", null);
        Question otherMain = activeQuestion("다른 메인");
        Question otherFollowUp = otherMain.addFollowUp("다른 꼬리", "요지", null);
        otherFollowUp.activate();
        InterviewSession session = start(List.of(main));
        InterviewAnswer parent = graded(session.getAnswers().getFirst());

        assertThatThrownBy(() -> session.addFollowUp(parent, inactive))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> session.addFollowUp(parent, otherFollowUp))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 꼬리_답변까지_채점되어야_완료할_수_있다() {
        Question main = activeQuestion("메인");
        Question followUpQuestion = main.addFollowUp("꼬리", "요지", null);
        followUpQuestion.activate();
        InterviewSession session = start(List.of(main));
        InterviewAnswer followUp = session.addFollowUp(graded(session.getAnswers().getFirst()), followUpQuestion);

        assertThatThrownBy(() -> session.complete(scoreCalculator))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.GRADING_NOT_FINISHED);

        graded(followUp);
        session.complete(scoreCalculator);
        assertThat(session.getStatus()).isEqualTo(SessionStatus.COMPLETED);
        assertThat(session.getTotalScore()).isEqualTo(81);   // 70 + (100 − 70) × 0.5 × 0.7 = 80.5
    }

    @Test
    void 꼬리_질문이_나올_수_없는_답변이_채점_중이면_GRADING으로_끝나고_모두_채점되면_COMPLETED가_된다() {
        InterviewSession session = start(List.of(activeQuestion("질문1"), activeQuestion("질문2")));
        InterviewAnswer first = graded(session.getAnswers().getFirst());
        InterviewAnswer second = session.getAnswers().get(1);
        second.submit("답변");   // GRADING

        session.complete(scoreCalculator);

        assertThat(session.getStatus()).isEqualTo(SessionStatus.GRADING);
        assertThat(session.getTotalScore()).isNull();
        assertThat(session.getCompletedAt()).isNotNull();

        second.complete(90);
        assertThat(session.finishIfAllGraded(scoreCalculator)).isTrue();
        assertThat(session.getStatus()).isEqualTo(SessionStatus.COMPLETED);
        assertThat(session.getTotalScore()).isEqualTo(80);   // (70 + 90) / 2
        assertThat(first.getStatus()).isEqualTo(AnswerStatus.COMPLETED);
    }

    @Test
    void 채점이_남았으면_GRADING을_유지한다() {
        InterviewSession session = start(List.of(activeQuestion("질문1"), activeQuestion("질문2")));
        graded(session.getAnswers().getFirst());
        session.getAnswers().get(1).submit("답변");
        session.complete(scoreCalculator);

        assertThat(session.finishIfAllGraded(scoreCalculator)).isFalse();
        assertThat(session.getStatus()).isEqualTo(SessionStatus.GRADING);
    }

    @Test
    void 진행_중인_면접은_채점이_끝나도_스스로_완료되지_않는다() {
        InterviewSession session = start(List.of(activeQuestion("질문")));
        graded(session.getAnswers().getFirst());

        assertThat(session.finishIfAllGraded(scoreCalculator)).isFalse();
        assertThat(session.getStatus()).isEqualTo(SessionStatus.IN_PROGRESS);
    }

    @Test
    void 꼬리_질문이_나올_수_있는_답변이_채점_중이면_완료할_수_없다() {
        Question main = activeQuestion("메인");
        main.addFollowUp("꼬리", "요지", null).activate();
        InterviewSession session = start(List.of(main));
        InterviewAnswer answer = session.getAnswers().getFirst();
        answer.submit("답변");

        assertThat(answer.isFollowUpPossible()).isTrue();
        assertThatThrownBy(() -> session.complete(scoreCalculator))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.GRADING_NOT_FINISHED);
    }

    @Test
    void 비활성_꼬리_질문만_있거나_꼬리_답변이면_꼬리_질문이_나올_수_없다() {
        Question main = activeQuestion("메인");
        Question followUpQuestion = main.addFollowUp("꼬리", "요지", null);
        InterviewSession session = start(List.of(main));
        InterviewAnswer parent = session.getAnswers().getFirst();

        assertThat(parent.isFollowUpPossible()).isFalse();   // 검수 전(비활성) 꼬리 질문

        followUpQuestion.activate();
        InterviewAnswer followUp = session.addFollowUp(graded(parent), followUpQuestion);
        assertThat(parent.isFollowUpPossible()).isTrue();
        assertThat(followUp.isFollowUpPossible()).isFalse();
    }

    @Test
    void 채점에_실패한_답변이_있으면_완료할_수_없다() {
        InterviewSession session = start(List.of(activeQuestion("질문")));
        InterviewAnswer answer = session.getAnswers().getFirst();
        answer.submit("답변");
        answer.fail();

        assertThatThrownBy(() -> session.complete(scoreCalculator))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.GRADING_NOT_FINISHED);
    }

    @Test
    void 채점_중인_면접은_채점에_실패한_답변만_다시_받는다() {
        InterviewSession session = start(List.of(activeQuestion("질문1"), activeQuestion("질문2")));
        InterviewAnswer completed = graded(session.getAnswers().getFirst());
        InterviewAnswer failed = session.getAnswers().get(1);
        failed.submit("답변");
        session.complete(scoreCalculator);
        failed.fail();

        session.requireAcceptingSubmission(failed);
        assertThatThrownBy(() -> session.requireAcceptingSubmission(completed))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.SESSION_NOT_IN_PROGRESS);
    }

    private InterviewAnswer graded(InterviewAnswer answer) {
        answer.submit("답변");
        answer.complete(70);
        return answer;
    }

    private InterviewSession start(List<Question> questions) {
        return InterviewSession.start(null, category, QuestionDifficulty.BEGINNER, questions);
    }

    private Question activeQuestion(String content) {
        Question question = Question.technical(category, content, "요지", QuestionDifficulty.BEGINNER);
        question.activate();
        return question;
    }
}
