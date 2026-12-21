package com.example.interview_backend.domain.grading;

import com.example.interview_backend.domain.category.Category;
import com.example.interview_backend.domain.interview.entity.InterviewAnswer;
import com.example.interview_backend.domain.interview.entity.InterviewSession;
import com.example.interview_backend.domain.question.Question;
import com.example.interview_backend.domain.question.QuestionDifficulty;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SessionScoreCalculatorTest {

    private final Category category = new Category("백엔드", null);
    private final SessionScoreCalculator calculator = calculator("0.5");

    private static SessionScoreCalculator calculator(String recoveryRatio) {
        ScoringProperties properties = new ScoringProperties();
        properties.setFollowUpRecoveryRatio(new BigDecimal(recoveryRatio));
        return new SessionScoreCalculator(properties);
    }

    /** 메인 질문마다 꼬리 질문 하나를 등록한 세션. 메인 답변을 차례로 mainScores로 채점한다 */
    private InterviewSession session(int... mainScores) {
        List<Question> questions = new ArrayList<>();
        for (int i = 0; i < mainScores.length; i++) {
            Question question = Question.technical(category, "질문" + i, "요지", QuestionDifficulty.BEGINNER);
            question.addFollowUp("꼬리" + i, "요지", null).activate();
            question.activate();
            questions.add(question);
        }
        InterviewSession session = InterviewSession.start(null, category, QuestionDifficulty.BEGINNER, questions);
        for (int i = 0; i < mainScores.length; i++) {
            graded(session.getAnswers().get(i), mainScores[i]);
        }
        return session;
    }

    /** index번째 메인 답변에 꼬리 질문을 출제하고 followUpScore로 채점한다 */
    private static void followUp(InterviewSession session, int index, int followUpScore) {
        InterviewAnswer main = session.getAnswers().stream().filter(a -> !a.isFollowUp()).toList().get(index);
        InterviewAnswer followUp = session.addFollowUp(main, main.getQuestion().getFollowUps().getFirst());
        graded(followUp, followUpScore);
    }

    private static void graded(InterviewAnswer answer, int score) {
        answer.submit("답변");
        answer.complete(score);
    }

    @Test
    void 꼬리_질문이_없으면_메인_점수의_평균이다() {
        InterviewSession session = session(80, 60, 100);

        assertThat(calculator.calculate(session.getAnswers())).isEqualTo(80);
    }

    @Test
    void 평균은_반올림한다() {
        assertThat(calculator.calculate(session(70, 75).getAnswers())).isEqualTo(73);   // 72.5
        assertThat(calculator.calculate(session(70, 70, 71).getAnswers())).isEqualTo(70);   // 70.33
    }

    @Test
    void 꼬리_답변으로_메인에서_놓친_점수의_일부를_만회한다() {
        InterviewSession session = session(60);
        followUp(session, 0, 100);

        assertThat(calculator.calculate(session.getAnswers())).isEqualTo(80);   // 60 + 40 × 0.5 × 1.0
    }

    @Test
    void 꼬리_답변_점수에_비례해_만회한다() {
        InterviewSession session = session(60);
        followUp(session, 0, 50);

        assertThat(calculator.calculate(session.getAnswers())).isEqualTo(70);   // 60 + 40 × 0.5 × 0.5
    }

    @Test
    void 꼬리_답변이_0점이어도_메인_점수보다_낮아지지_않는다() {
        InterviewSession session = session(60);
        followUp(session, 0, 0);

        assertThat(calculator.calculate(session.getAnswers())).isEqualTo(60);
    }

    @Test
    void 메인이_만점이면_꼬리_답변과_관계없이_만점이다() {
        InterviewSession session = session(100);
        followUp(session, 0, 20);

        assertThat(calculator.calculate(session.getAnswers())).isEqualTo(100);
    }

    @Test
    void 꼬리_질문은_자기_메인_질문_칸에만_반영된다() {
        InterviewSession session = session(60, 40);
        followUp(session, 1, 100);   // 두 번째 칸: 40 + 60 × 0.5 = 70

        assertThat(calculator.calculate(session.getAnswers())).isEqualTo(65);   // (60 + 70) / 2
    }

    @Test
    void 만회_비율을_설정값으로_조정한다() {
        InterviewSession session = session(60);
        followUp(session, 0, 100);

        assertThat(calculator("1").calculate(session.getAnswers())).isEqualTo(100);
        assertThat(calculator("0").calculate(session.getAnswers())).isEqualTo(60);
    }

    @Test
    void 채점되지_않은_답변이_있으면_계산할_수_없다() {
        Question question = Question.technical(category, "질문", "요지", QuestionDifficulty.BEGINNER);
        question.activate();
        InterviewSession session = InterviewSession.start(null, category, QuestionDifficulty.BEGINNER,
                List.of(question));

        assertThatThrownBy(() -> calculator.calculate(session.getAnswers()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> calculator.calculate(List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
