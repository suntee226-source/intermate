package com.example.interview_backend.domain.interview.service;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.config.JpaAuditingConfig;
import com.example.interview_backend.domain.category.Category;
import com.example.interview_backend.domain.category.service.CategoryService;
import com.example.interview_backend.domain.grading.SessionScoreCalculator;
import com.example.interview_backend.domain.grading.config.GradingConfig;
import com.example.interview_backend.domain.interview.dto.SessionStartRequest;
import com.example.interview_backend.domain.interview.entity.SessionStatus;
import com.example.interview_backend.domain.interview.repository.InterviewSessionRepository;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.question.Question;
import com.example.interview_backend.domain.question.QuestionDifficulty;
import com.example.interview_backend.support.MySqlTestcontainersConfig;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 같은 회원의 면접 시작 요청이 동시에 와도 진행 중 면접이 하나만 만들어지는지 검증한다.
 * 각 요청이 실제로 따로 커밋되어야 하므로 테스트 트랜잭션을 쓰지 않고, 만든 데이터는 직접 지운다.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({MySqlTestcontainersConfig.class, JpaAuditingConfig.class, GradingConfig.class,
        InterviewSessionService.class, CategoryService.class, SessionScoreCalculator.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class InterviewSessionStartConcurrencyTest {

    private static final int REQUESTS = 5;

    @Autowired
    InterviewSessionService sessionService;

    @Autowired
    InterviewSessionRepository sessionRepository;

    @Autowired
    EntityManager em;

    @Autowired
    PlatformTransactionManager transactionManager;

    private TransactionTemplate tx;
    private Long memberId;
    private Long categoryId;

    @BeforeEach
    void setUp() {
        tx = new TransactionTemplate(transactionManager);
        tx.executeWithoutResult(status -> {
            Member member = Member.createLocal("concurrency@example.com", "hash", "동시성", "0001", Instant.now());
            em.persist(member);
            Category category = new Category("동시성 카테고리", null);
            em.persist(category);
            Question question = Question.technical(category, "질문", "요지", QuestionDifficulty.BEGINNER);
            question.addKeyPoint("KP1", "포인트", 100);
            question.activate();
            em.persist(question);
            memberId = member.getId();
            categoryId = category.getId();
        });
    }

    @AfterEach
    void tearDown() {
        tx.executeWithoutResult(status -> {
            em.createQuery("delete from InterviewAnswer a where a.session.member.id = :memberId")
                    .setParameter("memberId", memberId).executeUpdate();
            em.createQuery("delete from InterviewSession s where s.member.id = :memberId")
                    .setParameter("memberId", memberId).executeUpdate();
            em.createQuery("delete from QuestionCriterion c where c.question.category.id = :categoryId")
                    .setParameter("categoryId", categoryId).executeUpdate();
            em.createQuery("delete from Question q where q.category.id = :categoryId")
                    .setParameter("categoryId", categoryId).executeUpdate();
            em.createQuery("delete from Category c where c.id = :categoryId")
                    .setParameter("categoryId", categoryId).executeUpdate();
            em.createQuery("delete from Member m where m.id = :memberId")
                    .setParameter("memberId", memberId).executeUpdate();
        });
    }

    @Test
    void 같은_회원이_동시에_시작해도_진행_중인_면접은_하나만_만들어진다() throws Exception {
        SessionStartRequest request = new SessionStartRequest(categoryId, QuestionDifficulty.BEGINNER, 1);
        CountDownLatch ready = new CountDownLatch(REQUESTS);
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(REQUESTS);

        List<Future<ErrorCode>> results = new ArrayList<>();
        try {
            Callable<ErrorCode> startOnce = () -> {
                ready.countDown();
                go.await();
                try {
                    sessionService.start(memberId, request);
                    return null;   // 성공
                } catch (BusinessException e) {
                    return e.getErrorCode();
                }
            };
            for (int i = 0; i < REQUESTS; i++) {
                results.add(pool.submit(startOnce));
            }
            ready.await(10, TimeUnit.SECONDS);
            go.countDown();

            List<ErrorCode> outcomes = new ArrayList<>();
            for (Future<ErrorCode> result : results) {
                outcomes.add(get(result));
            }

            assertThat(outcomes).filteredOn(code -> code == null).hasSize(1);
            assertThat(outcomes).filteredOn(code -> code != null)
                    .hasSize(REQUESTS - 1)
                    .containsOnly(ErrorCode.ACTIVE_SESSION_EXISTS);
        } finally {
            pool.shutdownNow();
        }

        long inProgress = tx.execute(status -> sessionRepository.findAll().stream()
                .filter(s -> s.getMember().getId().equals(memberId))
                .filter(s -> s.getStatus() == SessionStatus.IN_PROGRESS)
                .count());
        assertThat(inProgress).isEqualTo(1);
    }

    private static ErrorCode get(Future<ErrorCode> future) throws InterruptedException, ExecutionException {
        try {
            return future.get(30, TimeUnit.SECONDS);
        } catch (java.util.concurrent.TimeoutException e) {
            throw new AssertionError("시작 요청이 끝나지 않았습니다 (락 대기 교착 의심)", e);
        }
    }
}
