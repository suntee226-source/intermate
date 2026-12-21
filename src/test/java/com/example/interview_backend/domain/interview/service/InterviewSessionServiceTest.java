package com.example.interview_backend.domain.interview.service;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.config.JpaAuditingConfig;
import com.example.interview_backend.domain.board.dto.PageResponse;
import com.example.interview_backend.domain.category.Category;
import com.example.interview_backend.domain.category.service.CategoryService;
import com.example.interview_backend.domain.grading.SessionScoreCalculator;
import com.example.interview_backend.domain.grading.config.GradingConfig;
import com.example.interview_backend.domain.interview.dto.MySessionResponse;
import com.example.interview_backend.domain.interview.dto.SessionResponse;
import com.example.interview_backend.domain.interview.dto.SessionResponse.AnswerItem;
import com.example.interview_backend.domain.interview.dto.SessionStartRequest;
import com.example.interview_backend.domain.interview.entity.AiFeedback;
import com.example.interview_backend.domain.interview.entity.AnswerStatus;
import com.example.interview_backend.domain.interview.entity.InterviewAnswer;
import com.example.interview_backend.domain.interview.entity.InterviewSession;
import com.example.interview_backend.domain.interview.entity.SessionStatus;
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

import java.lang.reflect.RecordComponent;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({MySqlTestcontainersConfig.class, JpaAuditingConfig.class, GradingConfig.class,
        InterviewSessionService.class, CategoryService.class, SessionScoreCalculator.class})
class InterviewSessionServiceTest {

    @Autowired
    InterviewSessionService sessionService;

    @Autowired
    EntityManager em;

    private Member owner;
    private Member other;
    private Category backend;
    private Category spring;
    private Category frontend;
    private Question backend1;
    private Question backend2;
    private Question spring1;

    /**
     * 백엔드(하위: 스프링), 프론트엔드.
     * BEGINNER로 출제 가능한 백엔드 질문은 backend1, backend2, spring1 세 개뿐이다.
     */
    @BeforeEach
    void setUp() {
        owner = Member.createLocal("owner@example.com", "hash", "소유자", "0001", Instant.now());
        other = Member.createLocal("other@example.com", "hash", "다른사람", "0001", Instant.now());
        em.persist(owner);
        em.persist(other);

        backend = new Category("백엔드", null);
        spring = new Category("스프링", backend);
        frontend = new Category("프론트엔드", null);
        List.of(backend, spring, frontend).forEach(em::persist);

        backend1 = question(backend, "백엔드1", QuestionDifficulty.BEGINNER, true);
        backend2 = question(backend, "백엔드2", QuestionDifficulty.BEGINNER, true);
        spring1 = question(spring, "스프링1", QuestionDifficulty.BEGINNER, true);
        question(backend, "검수 전", QuestionDifficulty.BEGINNER, false);
        question(backend, "중급", QuestionDifficulty.INTERMEDIATE, true);
        question(frontend, "프론트1", QuestionDifficulty.BEGINNER, true);
        backend1.addFollowUp("백엔드1 꼬리", "요지", null).activate();   // 꼬리 질문은 메인으로 출제되지 않는다
        em.flush();
        em.clear();
    }

    private Question question(Category category, String content, QuestionDifficulty difficulty, boolean active) {
        Question question = Question.technical(category, content, "요지", difficulty);
        question.addKeyPoint("KP1", "포인트", 100);
        if (active) {
            question.activate();
        }
        em.persist(question);
        return question;
    }

    private SessionResponse start(Category category, Integer questionCount) {
        return sessionService.start(owner.getId(),
                new SessionStartRequest(category.getId(), QuestionDifficulty.BEGINNER, questionCount));
    }

    @Test
    void 고른_카테고리와_하위_카테고리의_같은_난이도_활성_메인_질문만_출제한다() {
        SessionResponse response = start(backend, 3);

        assertThat(response.status()).isEqualTo(SessionStatus.IN_PROGRESS);
        assertThat(response.category().name()).isEqualTo("백엔드");
        assertThat(response.difficulty()).isEqualTo(QuestionDifficulty.BEGINNER);
        assertThat(response.totalScore()).isNull();
        assertThat(response.answers()).extracting(AnswerItem::question)
                .containsExactlyInAnyOrder("백엔드1", "백엔드2", "스프링1");
        assertThat(response.answers()).extracting(AnswerItem::questionOrder).containsExactly(1, 2, 3);
        assertThat(response.answers()).allSatisfy(a -> {
            assertThat(a.answerId()).isNotNull();
            assertThat(a.followUp()).isFalse();
            assertThat(a.status()).isEqualTo(AnswerStatus.PENDING);
        });
    }

    @Test
    void 하위_카테고리를_고르면_그_카테고리_질문만_출제한다() {
        SessionResponse response = start(spring, 1);

        assertThat(response.answers()).extracting(AnswerItem::question).containsExactly("스프링1");
    }

    @Test
    void 후보_중_요청한_개수만큼_출제한다() {
        SessionResponse response = start(backend, 2);

        assertThat(response.answers()).hasSize(2);
        assertThat(response.answers()).extracting(AnswerItem::question)
                .isSubsetOf("백엔드1", "백엔드2", "스프링1")
                .doesNotHaveDuplicates();
    }

    @Test
    void 출제할_질문이_부족하면_409() {
        assertThatThrownBy(() -> start(backend, 4))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.NOT_ENOUGH_QUESTIONS);
        // 개수를 생략하면 5개
        assertThatThrownBy(() -> start(backend, null))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.NOT_ENOUGH_QUESTIONS);
    }

    @Test
    void 없는_카테고리면_404() {
        assertThatThrownBy(() -> sessionService.start(owner.getId(),
                new SessionStartRequest(-1L, QuestionDifficulty.BEGINNER, 1)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.CATEGORY_NOT_FOUND);
    }

    @Test
    void 다른_회원의_면접은_404() {
        Long sessionId = start(backend, 1).sessionId();

        assertThatThrownBy(() -> sessionService.get(other.getId(), sessionId))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.SESSION_NOT_FOUND);
        assertThatThrownBy(() -> sessionService.complete(other.getId(), sessionId))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.SESSION_NOT_FOUND);
    }

    @Test
    void 채점이_남았으면_완료할_수_없다() {
        Long sessionId = start(backend, 2).sessionId();

        assertThatThrownBy(() -> sessionService.complete(owner.getId(), sessionId))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.GRADING_NOT_FINISHED);
    }

    @Test
    void 진행_중에는_질문과_답변_상태만_보여주고_피드백과_총점은_숨긴다() {
        Long sessionId = sessionWithFollowUp();

        SessionResponse inProgress = sessionService.get(owner.getId(), sessionId);

        assertThat(inProgress.totalScore()).isNull();
        assertThat(inProgress.completedAt()).isNull();
        assertThat(inProgress.answers())
                .extracting(AnswerItem::question, AnswerItem::followUp, AnswerItem::status)
                .containsExactly(
                        tuple("백엔드1", false, AnswerStatus.COMPLETED),
                        tuple("백엔드1 꼬리", true, AnswerStatus.COMPLETED),
                        tuple("백엔드2", false, AnswerStatus.COMPLETED));
        assertThat(inProgress.answers().getFirst().answerText()).isEqualTo("백엔드1 답변");
        assertThat(inProgress.answers()).allSatisfy(a -> {
            assertThat(a.strengths()).isEmpty();
            assertThat(a.improvements()).isEmpty();
        });
    }

    @Test
    void 완료하면_세션_총점과_질문별_피드백을_함께_보여준다() {
        Long sessionId = sessionWithFollowUp();

        SessionResponse completed = sessionService.complete(owner.getId(), sessionId);

        // 칸1: 60 + (100 − 60) × 0.5 × 1.0 = 80, 칸2: 90 → (80 + 90) / 2 = 85
        assertThat(completed.status()).isEqualTo(SessionStatus.COMPLETED);
        assertThat(completed.totalScore()).isEqualTo(85);
        assertThat(completed.completedAt()).isNotNull();
        assertThat(completed.answers()).allSatisfy(a -> {
            assertThat(a.strengths()).containsExactly("원인을 설명했습니다.");
            assertThat(a.improvements()).containsExactly("해결책을 설명해 보세요.", "예시를 들어 보세요.");
        });
        em.flush();
        em.clear();

        SessionResponse reloaded = sessionService.get(owner.getId(), sessionId);
        assertThat(reloaded.totalScore()).isEqualTo(85);
        assertThat(reloaded.answers().getFirst().strengths()).containsExactly("원인을 설명했습니다.");
    }

    @Test
    void 꼬리_질문이_나올_수_없는_답변이_채점_중이면_GRADING으로_끝나고_피드백과_총점은_숨긴다() {
        Question main1 = em.find(Question.class, backend1.getId());
        InterviewSession session = InterviewSession.start(em.find(Member.class, owner.getId()),
                em.find(Category.class, backend.getId()), QuestionDifficulty.BEGINNER,
                List.of(main1, em.find(Question.class, backend2.getId())));
        em.persist(session);
        graded(session.getAnswers().get(0), "백엔드1 답변", 60);
        session.getAnswers().get(1).submit("백엔드2 답변");   // 꼬리 질문이 없는 질문, 채점 중
        em.flush();
        em.clear();

        SessionResponse grading = sessionService.complete(owner.getId(), session.getId());

        assertThat(grading.status()).isEqualTo(SessionStatus.GRADING);
        assertThat(grading.totalScore()).isNull();
        assertThat(grading.completedAt()).isNull();
        assertThat(grading.answers())
                .extracting(AnswerItem::question, AnswerItem::status, AnswerItem::followUpPossible)
                .containsExactly(
                        tuple("백엔드1", AnswerStatus.COMPLETED, true),
                        tuple("백엔드2", AnswerStatus.GRADING, false));
        assertThat(grading.answers()).allSatisfy(a -> assertThat(a.strengths()).isEmpty());
        // GRADING인 면접은 진행 중이 아니므로 새 면접을 시작할 수 있다
        assertThat(start(backend, 1).status()).isEqualTo(SessionStatus.IN_PROGRESS);
    }

    @Test
    void 꼬리_질문이_나올_수_있는_답변이_채점_중이면_완료할_수_없다() {
        Long sessionId = inProgressSession(backend1);
        em.find(InterviewSession.class, sessionId).getAnswers().getFirst().submit("답변");
        em.flush();
        em.clear();

        assertThatThrownBy(() -> sessionService.complete(owner.getId(), sessionId))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.GRADING_NOT_FINISHED);
    }

    @Test
    void 질문별_점수는_응답에_포함하지_않는다() {
        assertThat(AnswerItem.class.getRecordComponents())
                .extracting(RecordComponent::getName)
                .doesNotContain("score");
    }

    @Test
    void 진행_중인_면접이_있으면_새_면접을_시작할_수_없다() {
        start(backend, 1);

        assertThatThrownBy(() -> start(backend, 1))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.ACTIVE_SESSION_EXISTS);
    }

    @Test
    void 진행_중이던_면접을_완료하면_새_면접을_시작할_수_있다() {
        Long completed = sessionWithFollowUp();
        sessionService.complete(owner.getId(), completed);

        assertThat(start(backend, 1).status()).isEqualTo(SessionStatus.IN_PROGRESS);
    }

    @Test
    void 진행_중이던_면접을_중단하면_새_면접을_시작할_수_있다() {
        Long abandoned = start(backend, 1).sessionId();
        sessionService.abandon(owner.getId(), abandoned);
        em.flush();
        em.clear();

        assertThat(start(backend, 1).status()).isEqualTo(SessionStatus.IN_PROGRESS);
    }

    @Test
    void 면접을_중단해도_채점된_답변은_남고_피드백과_총점은_보여주지_않는다() {
        Long sessionId = sessionWithFollowUp();

        sessionService.abandon(owner.getId(), sessionId);
        em.flush();
        em.clear();

        SessionResponse abandoned = sessionService.get(owner.getId(), sessionId);
        assertThat(abandoned.status()).isEqualTo(SessionStatus.ABANDONED);
        assertThat(abandoned.totalScore()).isNull();
        assertThat(abandoned.completedAt()).isNull();
        assertThat(abandoned.answers())
                .extracting(AnswerItem::answerText, AnswerItem::status)
                .containsExactly(
                        tuple("백엔드1 답변", AnswerStatus.COMPLETED),
                        tuple("꼬리 답변", AnswerStatus.COMPLETED),
                        tuple("백엔드2 답변", AnswerStatus.COMPLETED));
        assertThat(abandoned.answers()).allSatisfy(a -> assertThat(a.strengths()).isEmpty());
    }

    @Test
    void 중단한_면접은_다시_중단하거나_완료할_수_없다() {
        Long sessionId = sessionWithFollowUp();
        sessionService.abandon(owner.getId(), sessionId);

        assertThatThrownBy(() -> sessionService.abandon(owner.getId(), sessionId))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.SESSION_NOT_IN_PROGRESS);
        assertThatThrownBy(() -> sessionService.complete(owner.getId(), sessionId))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.SESSION_NOT_IN_PROGRESS);
    }

    @Test
    void 완료한_면접은_중단할_수_없다() {
        Long sessionId = sessionWithFollowUp();
        sessionService.complete(owner.getId(), sessionId);

        assertThatThrownBy(() -> sessionService.abandon(owner.getId(), sessionId))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.SESSION_NOT_IN_PROGRESS);
        assertThat(sessionService.get(owner.getId(), sessionId).status()).isEqualTo(SessionStatus.COMPLETED);
    }

    @Test
    void 다른_회원의_면접은_중단할_수_없다() {
        Long sessionId = start(backend, 1).sessionId();

        assertThatThrownBy(() -> sessionService.abandon(other.getId(), sessionId))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.SESSION_NOT_FOUND);
        assertThat(sessionService.get(owner.getId(), sessionId).status()).isEqualTo(SessionStatus.IN_PROGRESS);
    }

    @Test
    void 다른_회원의_진행_중인_면접은_시작을_막지_않는다() {
        sessionService.start(other.getId(), new SessionStartRequest(backend.getId(), QuestionDifficulty.BEGINNER, 1));

        assertThat(start(backend, 1).status()).isEqualTo(SessionStatus.IN_PROGRESS);
    }

    @Test
    void 없는_회원이면_404() {
        assertThatThrownBy(() -> sessionService.start(-1L,
                new SessionStartRequest(backend.getId(), QuestionDifficulty.BEGINNER, 1)))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.MEMBER_NOT_FOUND);
    }

    @Test
    void 내_면접_목록은_본인_면접만_최신순으로_보여준다() {
        Long older = inProgressSession(backend1);
        Long newer = inProgressSession(backend1);
        sessionService.start(other.getId(),
                new SessionStartRequest(backend.getId(), QuestionDifficulty.BEGINNER, 1));
        em.flush();
        em.clear();

        PageResponse<MySessionResponse> page = sessionService.list(owner.getId(), null, 0, 10);

        assertThat(page.content()).extracting(MySessionResponse::sessionId).containsExactly(newer, older);
        assertThat(page.content().getFirst().category().name()).isEqualTo("백엔드");
    }

    @Test
    void 내_면접_목록은_상태로_걸러_볼_수_있다() {
        Long inProgress = inProgressSession(backend1);
        Long completed = sessionWithFollowUp();
        sessionService.complete(owner.getId(), completed);
        em.flush();
        em.clear();

        assertThat(sessionService.list(owner.getId(), SessionStatus.IN_PROGRESS, 0, 10).content())
                .extracting(MySessionResponse::sessionId).containsExactly(inProgress);
        assertThat(sessionService.list(owner.getId(), SessionStatus.COMPLETED, 0, 10).content())
                .extracting(MySessionResponse::sessionId).containsExactly(completed);
        assertThat(sessionService.list(owner.getId(), SessionStatus.ABANDONED, 0, 10).content())
                .isEmpty();
    }

    @Test
    void 내_면접_목록의_진행률은_꼬리_질문을_세지_않고_진행_중에는_총점을_숨긴다() {
        Long untouched = inProgressSession(backend1, backend2);
        Long graded = sessionWithFollowUp();
        em.flush();
        em.clear();

        List<MySessionResponse> content = sessionService.list(owner.getId(), null, 0, 10).content();

        assertThat(content).extracting(MySessionResponse::sessionId, MySessionResponse::totalQuestions,
                        MySessionResponse::answeredCount)
                .containsExactly(tuple(graded, 2, 2), tuple(untouched, 2, 0));
        assertThat(content).allSatisfy(item -> {
            assertThat(item.totalScore()).isNull();
            assertThat(item.completedAt()).isNull();
            assertThat(item.startedAt()).isNotNull();
        });
    }

    @Test
    void 내_면접_목록은_완료된_면접에만_총점과_완료_시각을_보여준다() {
        Long completed = sessionWithFollowUp();
        sessionService.complete(owner.getId(), completed);
        em.flush();
        em.clear();

        MySessionResponse item = sessionService.list(owner.getId(), null, 0, 10).content().getFirst();

        assertThat(item.status()).isEqualTo(SessionStatus.COMPLETED);
        assertThat(item.totalScore()).isEqualTo(85);
        assertThat(item.completedAt()).isNotNull();
    }

    @Test
    void 내_면접_목록은_페이지로_나누어_최신순으로_이어서_보여준다() {
        Long oldest = inProgressSession(backend1);
        Long middle = inProgressSession(backend1);
        Long newest = inProgressSession(backend1);
        em.flush();
        em.clear();

        PageResponse<MySessionResponse> first = sessionService.list(owner.getId(), null, 0, 2);
        PageResponse<MySessionResponse> second = sessionService.list(owner.getId(), null, 1, 2);

        assertThat(first.content()).extracting(MySessionResponse::sessionId).containsExactly(newest, middle);
        assertThat(second.content()).extracting(MySessionResponse::sessionId).containsExactly(oldest);
        assertThat(first.page()).isZero();
        assertThat(second.page()).isEqualTo(1);
        assertThat(first.size()).isEqualTo(2);
        assertThat(first.totalElements()).isEqualTo(3);
        assertThat(first.totalPages()).isEqualTo(2);
    }

    @Test
    void 상태로_거른_목록의_전체_개수는_그_상태의_면접만_센다() {
        inProgressSession(backend1);
        inProgressSession(backend1);
        Long completed = sessionWithFollowUp();
        sessionService.complete(owner.getId(), completed);
        em.flush();
        em.clear();

        PageResponse<MySessionResponse> inProgress =
                sessionService.list(owner.getId(), SessionStatus.IN_PROGRESS, 0, 1);

        assertThat(inProgress.content()).hasSize(1);
        assertThat(inProgress.totalElements()).isEqualTo(2);
        assertThat(inProgress.totalPages()).isEqualTo(2);
    }

    @Test
    void 범위를_넘어선_페이지는_빈_목록이고_전체_개수는_유지한다() {
        inProgressSession(backend1);
        em.flush();
        em.clear();

        PageResponse<MySessionResponse> page = sessionService.list(owner.getId(), null, 5, 10);

        assertThat(page.content()).isEmpty();
        assertThat(page.totalElements()).isEqualTo(1);
    }

    @Test
    void 재면접은_완료한_면접의_메인_질문을_같은_순서로_새_면접에_출제한다() {
        Long completed = sessionWithFollowUp();
        sessionService.complete(owner.getId(), completed);
        em.flush();
        em.clear();

        SessionResponse retried = sessionService.retry(owner.getId(), completed);

        assertThat(retried.sessionId()).isNotEqualTo(completed);
        assertThat(retried.status()).isEqualTo(SessionStatus.IN_PROGRESS);
        assertThat(retried.category().name()).isEqualTo("백엔드");
        assertThat(retried.difficulty()).isEqualTo(QuestionDifficulty.BEGINNER);
        assertThat(retried.totalScore()).isNull();
        // 꼬리 질문은 빼고 메인 질문만, 원래 순서대로
        assertThat(retried.answers())
                .extracting(AnswerItem::question, AnswerItem::questionOrder, AnswerItem::followUp, AnswerItem::status)
                .containsExactly(
                        tuple("백엔드1", 1, false, AnswerStatus.PENDING),
                        tuple("백엔드2", 2, false, AnswerStatus.PENDING));
        assertThat(retried.answers()).allSatisfy(a -> assertThat(a.answerText()).isNull());
    }

    @Test
    void 재면접해도_원래_면접은_바뀌지_않는다() {
        Long completed = sessionWithFollowUp();
        sessionService.complete(owner.getId(), completed);
        em.flush();
        em.clear();

        sessionService.retry(owner.getId(), completed);
        em.flush();
        em.clear();

        SessionResponse original = sessionService.get(owner.getId(), completed);
        assertThat(original.status()).isEqualTo(SessionStatus.COMPLETED);
        assertThat(original.totalScore()).isEqualTo(85);
        assertThat(original.answers())
                .extracting(AnswerItem::answerText)
                .containsExactly("백엔드1 답변", "꼬리 답변", "백엔드2 답변");
    }

    @Test
    void 재면접은_출제가_중단된_질문을_빼고_시작한다() {
        Long completed = sessionWithFollowUp();
        sessionService.complete(owner.getId(), completed);
        em.find(Question.class, backend1.getId()).deactivate();
        em.flush();
        em.clear();

        SessionResponse retried = sessionService.retry(owner.getId(), completed);

        assertThat(retried.answers())
                .extracting(AnswerItem::question, AnswerItem::questionOrder)
                .containsExactly(tuple("백엔드2", 1));
    }

    @Test
    void 다시_출제할_질문이_하나도_없으면_재면접은_409() {
        Long completed = sessionWithFollowUp();
        sessionService.complete(owner.getId(), completed);
        em.find(Question.class, backend1.getId()).deactivate();
        em.find(Question.class, backend2.getId()).deactivate();
        em.flush();
        em.clear();

        assertThatThrownBy(() -> sessionService.retry(owner.getId(), completed))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.NO_RETRY_QUESTIONS);
        assertThat(sessionService.list(owner.getId(), SessionStatus.IN_PROGRESS, 0, 10).content()).isEmpty();
    }

    @Test
    void 완료되지_않은_면접은_재면접할_수_없다() {
        Long inProgress = sessionWithFollowUp();
        assertThatThrownBy(() -> sessionService.retry(owner.getId(), inProgress))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.SESSION_NOT_COMPLETED);

        sessionService.abandon(owner.getId(), inProgress);
        assertThatThrownBy(() -> sessionService.retry(owner.getId(), inProgress))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.SESSION_NOT_COMPLETED);
    }

    @Test
    void 진행_중인_면접이_있으면_재면접할_수_없다() {
        Long completed = sessionWithFollowUp();
        sessionService.complete(owner.getId(), completed);
        start(backend, 1);

        assertThatThrownBy(() -> sessionService.retry(owner.getId(), completed))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.ACTIVE_SESSION_EXISTS);
    }

    @Test
    void 다른_회원의_면접은_재면접할_수_없다() {
        Long completed = sessionWithFollowUp();
        sessionService.complete(owner.getId(), completed);

        assertThatThrownBy(() -> sessionService.retry(other.getId(), completed))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.SESSION_NOT_FOUND);
        assertThatThrownBy(() -> sessionService.retry(owner.getId(), -1L))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.SESSION_NOT_FOUND);
    }

    @Test
    void 면접이_없으면_빈_목록을_돌려준다() {
        assertThat(sessionService.list(owner.getId(), null, 0, 10).content()).isEmpty();
    }

    /**
     * 서비스를 거치지 않고 진행 중 면접을 만든다. 시작 API는 진행 중 면접을 하나로 제한하므로,
     * 목록처럼 진행 중 면접이 여러 개 필요한 검증(제한 도입 전 데이터)에 쓴다.
     */
    private Long inProgressSession(Question... questions) {
        List<Question> managed = Arrays.stream(questions)
                .map(q -> em.find(Question.class, q.getId()))
                .toList();
        InterviewSession session = InterviewSession.start(em.find(Member.class, owner.getId()),
                em.find(Category.class, backend.getId()), QuestionDifficulty.BEGINNER, managed);
        em.persist(session);
        em.flush();
        em.clear();
        return session.getId();
    }

    /**
     * backend1(60점) → 꼬리(100점), backend2(90점)를 모두 채점한 진행 중 면접
     */
    private Long sessionWithFollowUp() {
        Question main1 = em.find(Question.class, backend1.getId());
        Question main2 = em.find(Question.class, backend2.getId());
        InterviewSession session = InterviewSession.start(em.find(Member.class, owner.getId()),
                em.find(Category.class, backend.getId()), QuestionDifficulty.BEGINNER, List.of(main1, main2));
        em.persist(session);

        InterviewAnswer first = session.getAnswers().get(0);
        InterviewAnswer second = session.getAnswers().get(1);
        graded(first, "백엔드1 답변", 60);
        graded(second, "백엔드2 답변", 90);
        InterviewAnswer followUp = session.addFollowUp(first, main1.getFollowUps().getFirst());
        em.persist(followUp);
        graded(followUp, "꼬리 답변", 100);
        em.flush();
        em.clear();
        return session.getId();
    }

    private void graded(InterviewAnswer answer, String text, int score) {
        answer.submit(text);
        answer.complete(score);
        em.persist(AiFeedback.create(answer, "{\"keyPoints\": []}", "원인을 설명했습니다.",
                "해결책을 설명해 보세요.\n예시를 들어 보세요.", false, "scoring-v1", "technical-v1", "gpt-5-mini"));
    }
}
