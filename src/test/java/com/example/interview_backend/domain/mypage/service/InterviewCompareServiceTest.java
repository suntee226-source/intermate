package com.example.interview_backend.domain.mypage.service;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.config.JpaAuditingConfig;
import com.example.interview_backend.domain.category.Category;
import com.example.interview_backend.domain.grading.SessionScoreCalculator;
import com.example.interview_backend.domain.grading.config.GradingConfig;
import com.example.interview_backend.domain.interview.entity.AiFeedback;
import com.example.interview_backend.domain.interview.entity.InterviewAnswer;
import com.example.interview_backend.domain.interview.entity.InterviewSession;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.mypage.dto.InterviewCompareResponse;
import com.example.interview_backend.domain.mypage.dto.InterviewCompareResponse.QuestionComparison;
import com.example.interview_backend.domain.mypage.dto.InterviewRecordResponse;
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

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({MySqlTestcontainersConfig.class, JpaAuditingConfig.class, GradingConfig.class,
        SessionScoreCalculator.class, InterviewCompareService.class})
class InterviewCompareServiceTest {

    @Autowired
    InterviewCompareService compareService;

    @Autowired
    SessionScoreCalculator scoreCalculator;

    @Autowired
    EntityManager em;

    private Member owner;
    private Member other;
    private Category backend;
    private Category frontend;
    private Question q1;
    private Question q2;
    private Question q3;
    private Question q1FollowUp;
    private Question front1;

    @BeforeEach
    void setUp() {
        owner = Member.createLocal("owner@example.com", "hash", "소유자", "0001", Instant.now());
        other = Member.createLocal("other@example.com", "hash", "다른사람", "0001", Instant.now());
        em.persist(owner);
        em.persist(other);

        backend = new Category("백엔드", null);
        frontend = new Category("프론트엔드", null);
        em.persist(backend);
        em.persist(frontend);

        q1 = question(backend, "질문1");
        q2 = question(backend, "질문2");
        q3 = question(backend, "질문3");
        front1 = question(frontend, "프론트1");
        q1FollowUp = q1.addFollowUp("질문1 꼬리", "요지", null);
        q1FollowUp.activate();
        em.flush();
    }

    @Test
    void 같은_질문끼리_묶고_꼬리_질문은_메인_질문_바로_뒤에_두며_점수_차이는_target_빼기_base다() {
        // base: 질문1(40) → 꼬리(50), 질문2(60) / target: 질문2(90), 질문1(80), 질문3(70)
        Long baseId = completedSession(owner, backend,
                List.of(q1, q2), Map.of(q1, 40, q2, 60), Map.of(q1, 50));
        Long targetId = completedSession(owner, backend,
                List.of(q2, q1, q3), Map.of(q2, 90, q1, 80, q3, 70), Map.of());

        InterviewCompareResponse response = compareService.compare(owner.getId(), baseId, targetId);

        assertThat(response.categoryName()).isEqualTo("백엔드");
        assertThat(response.base().interviewId()).isEqualTo(baseId);
        assertThat(response.target().interviewId()).isEqualTo(targetId);
        assertThat(response.totalScoreDiff())
                .isEqualTo(response.target().totalScore() - response.base().totalScore());
        assertThat(response.questions())
                .extracting(QuestionComparison::question, QuestionComparison::followUp,
                        c -> c.base() == null ? null : c.base().score(),
                        c -> c.target() == null ? null : c.target().score(),
                        QuestionComparison::scoreDiff)
                .containsExactly(
                        tuple("질문1", false, 40, 80, 40),
                        tuple("질문1 꼬리", true, 50, null, null),
                        tuple("질문2", false, 60, 90, 30),
                        tuple("질문3", false, null, 70, null));
        QuestionComparison followUpRow = response.questions().get(1);
        assertThat(followUpRow.parentQuestionId()).isEqualTo(q1.getId());
        assertThat(followUpRow.base().improvements()).isEqualTo("개선점");
        assertThat(response.questions().get(0).target().questionOrder()).isEqualTo(2);
    }

    @Test
    void 카테고리가_다르면_비교할_수_없다() {
        Long baseId = completedSession(owner, backend, List.of(q1), Map.of(q1, 50), Map.of());
        Long targetId = completedSession(owner, frontend, List.of(front1), Map.of(front1, 50), Map.of());

        assertThatThrownBy(() -> compareService.compare(owner.getId(), baseId, targetId))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.COMPARE_CATEGORY_MISMATCH);
    }

    @Test
    void 다른_회원의_면접이나_완료되지_않은_면접은_찾을_수_없다() {
        Long mine = completedSession(owner, backend, List.of(q1), Map.of(q1, 50), Map.of());
        Long others = completedSession(other, backend, List.of(q1), Map.of(q1, 50), Map.of());
        Long inProgress = inProgressSession(owner, backend, List.of(q2));

        assertThatThrownBy(() -> compareService.compare(owner.getId(), mine, others))
                .extracting("errorCode").isEqualTo(ErrorCode.SESSION_NOT_FOUND);
        assertThatThrownBy(() -> compareService.compare(owner.getId(), mine, inProgress))
                .extracting("errorCode").isEqualTo(ErrorCode.SESSION_NOT_FOUND);
    }

    @Test
    void 같은_면접끼리는_비교할_수_없다() {
        Long id = completedSession(owner, backend, List.of(q1), Map.of(q1, 50), Map.of());

        assertThatThrownBy(() -> compareService.compare(owner.getId(), id, id))
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_INPUT);
    }

    @Test
    void 비교_후보는_같은_카테고리의_완료된_내_면접만_최신순으로_기준_면접을_빼고_보여준다() {
        Long base = completedSession(owner, backend, List.of(q1), Map.of(q1, 50), Map.of());
        Long older = completedSession(owner, backend, List.of(q2), Map.of(q2, 60), Map.of());
        Long newer = completedSession(owner, backend, List.of(q3), Map.of(q3, 70), Map.of());
        completedSession(owner, frontend, List.of(front1), Map.of(front1, 80), Map.of());
        completedSession(other, backend, List.of(q1), Map.of(q1, 90), Map.of());
        inProgressSession(owner, backend, List.of(q2));

        List<InterviewRecordResponse> comparables = compareService.comparables(owner.getId(), base, 0, 10);

        assertThat(comparables).extracting(InterviewRecordResponse::interviewId).containsExactly(newer, older);
    }

    private Question question(Category category, String content) {
        Question question = Question.technical(category, content, "요지", QuestionDifficulty.BEGINNER);
        question.addKeyPoint("KP1", "포인트", 100);
        question.activate();
        em.persist(question);
        return question;
    }

    private Long completedSession(Member member, Category category, List<Question> questions,
                                  Map<Question, Integer> scores, Map<Question, Integer> followUpScores) {
        InterviewSession session = InterviewSession.start(member, category, QuestionDifficulty.BEGINNER, questions);
        em.persist(session);
        for (InterviewAnswer answer : List.copyOf(session.getAnswers())) {
            graded(answer, scores.get(answer.getQuestion()));
            Integer followUpScore = followUpScores.get(answer.getQuestion());
            if (followUpScore != null) {
                InterviewAnswer followUp = session.addFollowUp(answer, answer.getQuestion().getFollowUps().getFirst());
                em.persist(followUp);
                graded(followUp, followUpScore);
            }
        }
        session.complete(scoreCalculator);
        em.flush();
        em.clear();
        reattach();
        return session.getId();
    }

    private Long inProgressSession(Member member, Category category, List<Question> questions) {
        InterviewSession session = InterviewSession.start(member, category, QuestionDifficulty.BEGINNER, questions);
        em.persist(session);
        em.flush();
        em.clear();
        reattach();
        return session.getId();
    }

    // em.clear() 뒤에도 다음 세션을 만들 때 쓸 수 있도록 픽스처를 다시 관리 상태로 가져온다
    private void reattach() {
        owner = em.find(Member.class, owner.getId());
        other = em.find(Member.class, other.getId());
        backend = em.find(Category.class, backend.getId());
        frontend = em.find(Category.class, frontend.getId());
        q1 = em.find(Question.class, q1.getId());
        q2 = em.find(Question.class, q2.getId());
        q3 = em.find(Question.class, q3.getId());
        front1 = em.find(Question.class, front1.getId());
    }

    private void graded(InterviewAnswer answer, int score) {
        answer.submit("답변");
        answer.complete(score);
        em.persist(AiFeedback.create(answer, "{\"keyPoints\": []}", "강점", "개선점",
                false, "scoring-v1", "technical-v1", "gpt-5-mini"));
    }
}
