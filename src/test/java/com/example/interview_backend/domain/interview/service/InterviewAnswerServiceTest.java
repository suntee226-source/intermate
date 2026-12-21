package com.example.interview_backend.domain.interview.service;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.config.JpaAuditingConfig;
import com.example.interview_backend.domain.category.Category;
import com.example.interview_backend.domain.grading.ScoringProperties;
import com.example.interview_backend.domain.grading.SessionScoreCalculator;
import com.example.interview_backend.domain.interview.dto.AnswerGradingResponse;
import com.example.interview_backend.domain.interview.entity.AiFeedback;
import com.example.interview_backend.domain.interview.entity.AnswerStatus;
import com.example.interview_backend.domain.interview.entity.InterviewAnswer;
import com.example.interview_backend.domain.interview.entity.InterviewSession;
import com.example.interview_backend.domain.interview.event.AnswerSubmittedEvent;
import com.example.interview_backend.domain.member.entity.Member;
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
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({MySqlTestcontainersConfig.class, JpaAuditingConfig.class, InterviewAnswerService.class})
@RecordApplicationEvents
class InterviewAnswerServiceTest {

    @Autowired
    InterviewAnswerService answerService;

    @Autowired
    EntityManager em;

    @Autowired
    ApplicationEvents events;

    private Member owner;
    private Member other;
    private InterviewSession session;
    private InterviewAnswer answer;

    @BeforeEach
    void setUp() {
        owner = Member.createLocal("owner@example.com", "hash", "소유자", "0001", Instant.now());
        other = Member.createLocal("other@example.com", "hash", "다른사람", "0001", Instant.now());
        em.persist(owner);
        em.persist(other);
        Category category = new Category("백엔드", null);
        em.persist(category);
        Question question = Question.technical(category, "질문", "요지", QuestionDifficulty.BEGINNER);
        question.addKeyPoint("KP1", "포인트", 100);
        question.activate();
        em.persist(question);
        session = InterviewSession.start(owner, category, QuestionDifficulty.BEGINNER, List.of(question));
        em.persist(session);
        answer = session.getAnswers().getFirst();
        em.flush();
        em.clear();
    }

    @Test
    void 답변을_제출하면_GRADING이_되고_채점_이벤트를_발행한다() {
        AnswerGradingResponse response = answerService.submit(owner.getId(), answer.getId(), "제출한 답변");

        assertThat(response.status()).isEqualTo(AnswerStatus.GRADING);
        assertThat(events.stream(AnswerSubmittedEvent.class))
                .containsExactly(new AnswerSubmittedEvent(answer.getId()));
        em.flush();
        em.clear();
        InterviewAnswer saved = em.find(InterviewAnswer.class, answer.getId());
        assertThat(saved.getAnswerText()).isEqualTo("제출한 답변");
        assertThat(saved.getStatus()).isEqualTo(AnswerStatus.GRADING);
    }

    @Test
    void 다른_회원의_답변은_없는_답변처럼_404() {
        assertThatThrownBy(() -> answerService.submit(other.getId(), answer.getId(), "답변"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.ANSWER_NOT_FOUND);
        assertThatThrownBy(() -> answerService.getGrading(other.getId(), answer.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.ANSWER_NOT_FOUND);
        assertThat(events.stream(AnswerSubmittedEvent.class)).isEmpty();
    }

    @Test
    void 없는_답변은_404() {
        assertThatThrownBy(() -> answerService.submit(owner.getId(), Long.MAX_VALUE, "답변"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.ANSWER_NOT_FOUND);
    }

    @Test
    void 진행_중이_아닌_면접에는_제출할_수_없다() {
        em.find(InterviewSession.class, session.getId()).abandon();
        em.flush();
        em.clear();

        assertThatThrownBy(() -> answerService.submit(owner.getId(), answer.getId(), "답변"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.SESSION_NOT_IN_PROGRESS);
    }

    @Test
    void 채점_중인_답변은_다시_제출할_수_없다() {
        answerService.submit(owner.getId(), answer.getId(), "첫 답변");

        assertThatThrownBy(() -> answerService.submit(owner.getId(), answer.getId(), "두 번째"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.ANSWER_ALREADY_SUBMITTED);
    }

    @Test
    void 채점에_실패한_답변은_다시_제출할_수_있다() {
        answerService.submit(owner.getId(), answer.getId(), "첫 답변");
        em.flush();
        em.find(InterviewAnswer.class, answer.getId()).fail();
        em.flush();
        em.clear();

        AnswerGradingResponse response = answerService.submit(owner.getId(), answer.getId(), "다시 제출");

        assertThat(response.status()).isEqualTo(AnswerStatus.GRADING);
        assertThat(events.stream(AnswerSubmittedEvent.class)).hasSize(2);
    }

    @Test
    void 면접을_끝내고_채점_중이면_채점에_실패한_답변만_다시_제출할_수_있다() {
        InterviewAnswer failed = em.find(InterviewAnswer.class, answer.getId());
        failed.submit("첫 답변");
        failed.getSession().complete(new SessionScoreCalculator(new ScoringProperties()));   // 면접 GRADING
        failed.fail();
        em.flush();
        em.clear();

        AnswerGradingResponse response = answerService.submit(owner.getId(), answer.getId(), "첫 답변");

        assertThat(response.status()).isEqualTo(AnswerStatus.GRADING);
        assertThatThrownBy(() -> answerService.submit(owner.getId(), answer.getId(), "또 제출"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.SESSION_NOT_IN_PROGRESS);
    }

    @Test
    void 활성_꼬리_질문이_있는_메인_답변만_꼬리_질문이_나올_수_있다고_알려준다() {
        assertThat(answerService.submit(owner.getId(), answer.getId(), "답변").followUpPossible()).isFalse();

        InterviewAnswer main = em.find(InterviewAnswer.class, answer.getId());
        main.getQuestion().addFollowUp("꼬리 질문", "요지", null).activate();
        em.flush();
        em.clear();

        assertThat(answerService.getGrading(owner.getId(), answer.getId()).followUpPossible()).isTrue();
    }

    @Test
    void 채점이_끝나도_피드백_없이_상태만_조회한다() {
        InterviewAnswer graded = em.find(InterviewAnswer.class, answer.getId());
        graded.submit("답변");
        graded.complete(85);
        em.persist(AiFeedback.create(graded, "{\"keyPoints\": []}", "잘한 점1\n잘한 점2", "보완할 점",
                false, "scoring-v1", "technical-v1", "gpt-5-mini"));
        em.flush();
        em.clear();

        AnswerGradingResponse response = answerService.getGrading(owner.getId(), answer.getId());

        assertThat(response.status()).isEqualTo(AnswerStatus.COMPLETED);
        assertThat(response.followUp()).isNull();
    }

    @Test
    void 꼬리_질문이_출제되면_꼬리_답변_ID와_질문을_함께_조회한다() {
        InterviewAnswer graded = em.find(InterviewAnswer.class, answer.getId());
        Question followUpQuestion = graded.getQuestion().addFollowUp("꼬리 질문", "요지", null);
        followUpQuestion.activate();
        graded.submit("답변");
        graded.complete(85);
        InterviewAnswer followUp = graded.getSession().addFollowUp(graded, followUpQuestion);
        em.flush();
        em.clear();

        AnswerGradingResponse response = answerService.getGrading(owner.getId(), answer.getId());
        AnswerGradingResponse followUpResponse = answerService.getGrading(owner.getId(), followUp.getId());

        assertThat(response.followUp().answerId()).isEqualTo(followUp.getId());
        assertThat(response.followUp().question()).isEqualTo("꼬리 질문");
        assertThat(followUpResponse.status()).isEqualTo(AnswerStatus.PENDING);
        assertThat(followUpResponse.followUp()).isNull();
    }

    @Test
    void 점수와_피드백은_응답에_포함하지_않는다() {
        assertThat(AnswerGradingResponse.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .doesNotContain("score", "strengths", "improvements");
    }

    @Test
    void 채점_전에는_피드백_없이_상태만_조회한다() {
        AnswerGradingResponse response = answerService.getGrading(owner.getId(), answer.getId());

        assertThat(response.status()).isEqualTo(AnswerStatus.PENDING);
    }
}
