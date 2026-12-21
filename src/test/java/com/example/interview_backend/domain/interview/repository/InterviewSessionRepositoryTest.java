package com.example.interview_backend.domain.interview.repository;

import com.example.interview_backend.config.JpaAuditingConfig;
import com.example.interview_backend.domain.category.Category;
import com.example.interview_backend.domain.interview.dto.SessionProgress;
import com.example.interview_backend.domain.interview.entity.AnswerStatus;
import com.example.interview_backend.domain.interview.entity.InterviewAnswer;
import com.example.interview_backend.domain.interview.entity.InterviewSession;
import com.example.interview_backend.domain.interview.entity.SessionStatus;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.question.Question;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@DataJpaTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({MySqlTestcontainersConfig.class, JpaAuditingConfig.class})
class InterviewSessionRepositoryTest {

    @Autowired
    InterviewSessionRepository sessionRepository;

    @Autowired
    InterviewAnswerRepository answerRepository;

    @Autowired
    EntityManager em;

    Statistics statistics;
    Member member;
    Category category;

    @BeforeEach
    void setUp() {
        statistics = em.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        member = Member.createLocal("tester@example.com", "hash", "테스터", "0001", Instant.now());
        em.persist(member);
        category = new Category("백엔드", null);
        em.persist(category);
    }

    @Test
    void 세션을_저장하면_답변도_함께_저장되고_상세는_질문_순서대로_쿼리_한_번에_조회된다() {
        Question first = activeQuestion("첫 번째 질문");
        Question second = activeQuestion("두 번째 질문");
        Question third = activeQuestion("세 번째 질문");
        InterviewSession session = sessionRepository.save(start(List.of(third, first, second)));
        em.flush();
        em.clear();
        statistics.clear();

        InterviewSession found = sessionRepository.findWithAnswersById(session.getId()).orElseThrow();

        assertThat(found.getAnswers())
                .extracting(InterviewAnswer::getQuestionOrder, a -> a.getQuestion().getContent(), InterviewAnswer::getStatus)
                .containsExactly(
                        tuple(1, "세 번째 질문", AnswerStatus.PENDING),
                        tuple(2, "첫 번째 질문", AnswerStatus.PENDING),
                        tuple(3, "두 번째 질문", AnswerStatus.PENDING));
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void 회원별_면접_기록은_최신순으로_조회된다() {
        Question question = activeQuestion("질문");
        InterviewSession older = sessionRepository.save(start(List.of(question)));
        InterviewSession newer = sessionRepository.save(start(List.of(question)));
        Member other = Member.createLocal("other@example.com", "hash", "다른회원", "0001", Instant.now());
        em.persist(other);
        sessionRepository.save(InterviewSession.start(other, category, QuestionDifficulty.BEGINNER, List.of(question)));
        em.flush();
        em.clear();

        Page<InterviewSession> page = sessionRepository.findByMemberIdOrderByCreatedAtDescIdDesc(
                member.getId(), PageRequest.of(0, 10));

        assertThat(page.getContent()).extracting(InterviewSession::getId)
                .containsExactly(newer.getId(), older.getId());
    }

    @Test
    void 상태로_걸러_조회하고_목록_조회는_카테고리까지_쿼리_한_번에_가져온다() {
        Question question = activeQuestion("질문");
        InterviewSession inProgress = sessionRepository.save(start(List.of(question)));
        InterviewSession abandoned = sessionRepository.save(start(List.of(question)));
        abandoned.abandon();
        em.flush();
        em.clear();
        statistics.clear();

        Page<InterviewSession> page = sessionRepository.findByMemberIdAndStatusOrderByCreatedAtDescIdDesc(
                member.getId(), SessionStatus.IN_PROGRESS, PageRequest.of(0, 10));
        String categoryName = page.getContent().get(0).getCategory().getName();

        assertThat(page.getContent()).extracting(InterviewSession::getId).containsExactly(inProgress.getId());
        assertThat(categoryName).isEqualTo("백엔드");
        // 목록 한 번 + 전체 개수 한 번. 카테고리를 읽어도 쿼리가 늘지 않는다
        assertThat(statistics.getPrepareStatementCount()).isLessThanOrEqualTo(2);
    }

    @Test
    void 진행률은_면접마다_메인_질문_수와_채점_완료_수를_한_번에_집계한다() {
        Question first = activeQuestion("첫 번째 질문");
        Question second = activeQuestion("두 번째 질문");
        InterviewSession partial = sessionRepository.save(start(List.of(first, second)));
        InterviewSession untouched = sessionRepository.save(start(List.of(first)));
        InterviewAnswer answer = partial.getAnswers().get(0);
        answer.submit("답변");
        answer.complete(80);
        em.flush();
        em.clear();
        statistics.clear();

        List<SessionProgress> progress = answerRepository.findProgressBySessionIds(
                List.of(partial.getId(), untouched.getId()));

        assertThat(progress)
                .extracting(SessionProgress::sessionId, SessionProgress::totalQuestions, SessionProgress::answeredCount)
                .containsExactlyInAnyOrder(
                        tuple(partial.getId(), 2L, 1L),
                        tuple(untouched.getId(), 1L, 0L));
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
    }

    private InterviewSession start(List<Question> questions) {
        return InterviewSession.start(member, category, QuestionDifficulty.BEGINNER, questions);
    }

    private Question activeQuestion(String content) {
        Question question = Question.technical(category, content, "요지", QuestionDifficulty.BEGINNER);
        question.addKeyPoint("KP1", "포인트", 100);
        question.activate();
        em.persist(question);
        return question;
    }
}
