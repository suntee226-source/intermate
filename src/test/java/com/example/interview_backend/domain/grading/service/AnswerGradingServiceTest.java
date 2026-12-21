package com.example.interview_backend.domain.grading.service;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.config.JpaAuditingConfig;
import com.example.interview_backend.domain.category.Category;
import com.example.interview_backend.domain.grading.Coverage;
import com.example.interview_backend.domain.grading.JudgementsJsonConverter;
import com.example.interview_backend.domain.grading.ScoreCalculator;
import com.example.interview_backend.domain.grading.SessionScoreCalculator;
import com.example.interview_backend.domain.grading.TechnicalGrader;
import com.example.interview_backend.domain.grading.config.GradingConfig;
import com.example.interview_backend.domain.grading.dto.KeyPointJudgement;
import com.example.interview_backend.domain.grading.dto.TechnicalGrading;
import com.example.interview_backend.domain.grading.dto.TechnicalGradingResult;
import com.example.interview_backend.domain.interview.entity.AiFeedback;
import com.example.interview_backend.domain.interview.entity.AnswerStatus;
import com.example.interview_backend.domain.interview.entity.InterviewAnswer;
import com.example.interview_backend.domain.interview.entity.InterviewSession;
import com.example.interview_backend.domain.interview.entity.SessionStatus;
import com.example.interview_backend.domain.interview.repository.AiFeedbackRepository;
import com.example.interview_backend.domain.interview.repository.InterviewAnswerRepository;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.question.Question;
import com.example.interview_backend.domain.question.QuestionDifficulty;
import com.example.interview_backend.support.MySqlTestcontainersConfig;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 서비스가 직접 트랜잭션을 나누므로 테스트 트랜잭션을 끄고 실제 커밋 결과를 확인한다.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@Import({MySqlTestcontainersConfig.class, JpaAuditingConfig.class, GradingConfig.class,
        AnswerGradingService.class, ScoreCalculator.class, SessionScoreCalculator.class, JudgementsJsonConverter.class,
        AnswerGradingServiceTest.JsonConfig.class})
class AnswerGradingServiceTest {

    @TestConfiguration
    static class JsonConfig {
        @Bean
        JsonMapper jsonMapper() {
            return JsonMapper.builder().build();
        }
    }

    @MockitoBean
    TechnicalGrader technicalGrader;

    @Autowired
    AnswerGradingService gradingService;

    @Autowired
    InterviewAnswerRepository answerRepository;

    @Autowired
    AiFeedbackRepository feedbackRepository;

    @Autowired
    SessionScoreCalculator sessionScoreCalculator;

    @Autowired
    EntityManager em;

    @Autowired
    PlatformTransactionManager transactionManager;

    private TechnicalGrading grading(Coverage kp1, Coverage kp2) {
        return grading(kp1, kp2, false);
    }

    private TechnicalGrading grading(Coverage kp1, Coverage kp2, boolean manipulationAttempt) {
        TechnicalGradingResult result = new TechnicalGradingResult(
                List.of(new KeyPointJudgement("KP1", kp1, "근거1"), new KeyPointJudgement("KP2", kp2, "근거2")),
                List.of(), List.of(),
                List.of("원인을 정확히 설명했습니다."),
                List.of("해결책을 더 설명해 보세요.", "예시를 들어 보세요."),
                manipulationAttempt);
        return new TechnicalGrading(result, "technical-v1", "gpt-5-mini-2025-08-07");
    }

    /** 질문(KP1 60, KP2 40)을 출제한 세션을 만들고, submitText가 있으면 답변을 제출(GRADING)한다 */
    private Long createAnswer(String submitText, boolean deactivateQuestion) {
        return new TransactionTemplate(transactionManager).execute(status -> {
            Member member = Member.createLocal(UUID.randomUUID() + "@example.com", "hash",
                    "t" + UUID.randomUUID().toString().substring(0, 8), "0001", Instant.now());
            em.persist(member);
            Category category = new Category("백엔드", null);
            em.persist(category);
            Question question = Question.technical(category, "N+1 문제란?", "요지", QuestionDifficulty.BEGINNER);
            question.addKeyPoint("KP1", "원인", 60);
            question.addKeyPoint("KP2", "해결책", 40);
            question.activate();
            em.persist(question);

            InterviewSession session = InterviewSession.start(member, category, QuestionDifficulty.BEGINNER,
                    List.of(question));
            em.persist(session);
            InterviewAnswer answer = session.getAnswers().getFirst();
            if (submitText != null) {
                answer.submit(submitText);
            }
            if (deactivateQuestion) {
                question.deactivate();
            }
            em.flush();
            return answer.getId();
        });
    }

    /**
     * 메인 질문(KP1, KP2)에 꼬리 질문 두 개(KP2 조건, 조건 없음)를 등록하고 메인 답변을 제출(GRADING)한다.
     * 꼬리 질문도 KP1, KP2 기준을 가진다.
     */
    private Long createAnswerWithFollowUps(boolean abandonSession) {
        return new TransactionTemplate(transactionManager).execute(status -> {
            Member member = Member.createLocal(UUID.randomUUID() + "@example.com", "hash",
                    "t" + UUID.randomUUID().toString().substring(0, 8), "0001", Instant.now());
            em.persist(member);
            Category category = new Category("백엔드", null);
            em.persist(category);
            Question question = Question.technical(category, "N+1 문제란?", "요지", QuestionDifficulty.BEGINNER);
            question.addKeyPoint("KP1", "원인", 60);
            question.addKeyPoint("KP2", "해결책", 40);
            activeFollowUp(question, "N+1은 어떻게 해결하나요?", "KP2");
            activeFollowUp(question, "페치 조인의 한계는?", null);
            question.activate();
            em.persist(question);

            InterviewSession session = InterviewSession.start(member, category, QuestionDifficulty.BEGINNER,
                    List.of(question));
            em.persist(session);
            InterviewAnswer answer = session.getAnswers().getFirst();
            answer.submit("지연 로딩 때문에 쿼리가 N번 더 나갑니다");
            if (abandonSession) {
                session.abandon();
            }
            em.flush();
            return answer.getId();
        });
    }

    /**
     * 꼬리 질문이 없는 질문 두 개(KP1 60, KP2 40)를 출제하고, 첫 답변은 70점으로 채점, 두 번째 답변은 제출(GRADING)한 뒤
     * 면접을 끝낸다(GRADING). 두 번째 답변 ID를 돌려준다.
     */
    private Long gradingSessionWithLastAnswerGrading() {
        return new TransactionTemplate(transactionManager).execute(status -> {
            Member member = Member.createLocal(UUID.randomUUID() + "@example.com", "hash",
                    "t" + UUID.randomUUID().toString().substring(0, 8), "0001", Instant.now());
            em.persist(member);
            Category category = new Category("백엔드", null);
            em.persist(category);
            List<Question> questions = List.of(
                    Question.technical(category, "질문1", "요지", QuestionDifficulty.BEGINNER),
                    Question.technical(category, "질문2", "요지", QuestionDifficulty.BEGINNER));
            questions.forEach(q -> {
                q.addKeyPoint("KP1", "원인", 60);
                q.addKeyPoint("KP2", "해결책", 40);
                q.activate();
                em.persist(q);
            });

            InterviewSession session = InterviewSession.start(member, category, QuestionDifficulty.BEGINNER, questions);
            em.persist(session);
            InterviewAnswer first = session.getAnswers().get(0);
            first.submit("답변1");
            first.complete(70);
            InterviewAnswer second = session.getAnswers().get(1);
            second.submit("답변2");
            session.complete(sessionScoreCalculator);
            em.flush();
            return second.getId();
        });
    }

    private InterviewSession sessionOf(Long answerId) {
        return new TransactionTemplate(transactionManager).execute(status -> {
            InterviewSession session = answerRepository.findById(answerId).orElseThrow().getSession();
            session.getStatus();   // 프록시 초기화
            return session;
        });
    }

    private static void activeFollowUp(Question main, String content, String trigger) {
        Question followUp = main.addFollowUp(content, "요지", trigger);
        followUp.addKeyPoint("KP1", "포인트1", 60);
        followUp.addKeyPoint("KP2", "포인트2", 40);
        followUp.activate();
    }

    private Optional<InterviewAnswer> followUpOf(Long answerId) {
        return answerRepository.findWithQuestionByParentAnswerId(answerId);
    }

    private InterviewAnswer reload(Long answerId) {
        return answerRepository.findById(answerId).orElseThrow();
    }

    @Test
    void 채점에_성공하면_점수와_피드백을_저장하고_COMPLETED가_된다() {
        Long answerId = createAnswer("지연 로딩 때문에 쿼리가 N번 더 나갑니다", false);
        when(technicalGrader.grade(any(), anyString())).thenReturn(grading(Coverage.FULL, Coverage.PARTIAL));

        gradingService.grade(answerId);

        InterviewAnswer answer = reload(answerId);
        assertThat(answer.getStatus()).isEqualTo(AnswerStatus.COMPLETED);
        assertThat(answer.getScore()).isEqualTo(80);   // 60 × 1.0 + 40 × 0.5

        AiFeedback feedback = feedbackRepository.findByAnswerId(answerId).orElseThrow();
        assertThat(feedback.getJudgements()).contains("KP1", "FULL", "KP2", "PARTIAL");
        assertThat(feedback.getStrengths()).isEqualTo("원인을 정확히 설명했습니다.");
        assertThat(feedback.getImprovements()).isEqualTo("해결책을 더 설명해 보세요.\n예시를 들어 보세요.");
        assertThat(feedback.isManipulationAttempt()).isFalse();
        assertThat(feedback.getScoringPolicyVersion()).isEqualTo("scoring-v1");
        assertThat(feedback.getPromptVersion()).isEqualTo("technical-v1");
        assertThat(feedback.getModel()).isEqualTo("gpt-5-mini-2025-08-07");
    }

    @Test
    void 지원자_답변과_채점_기준을_함께_넘긴다() {
        Long answerId = createAnswer("제출한 답변", false);
        when(technicalGrader.grade(any(), anyString())).thenReturn(grading(Coverage.FULL, Coverage.FULL));

        gradingService.grade(answerId);

        verify(technicalGrader).grade(org.mockito.ArgumentMatchers.argThat(q -> q.getCriteria().size() == 2),
                org.mockito.ArgumentMatchers.eq("제출한 답변"));
    }

    @Test
    void AI_채점이_실패하면_FAILED가_되고_피드백은_저장하지_않는다() {
        Long answerId = createAnswer("답변", false);
        when(technicalGrader.grade(any(), anyString()))
                .thenThrow(new BusinessException(ErrorCode.AI_INVALID_RESPONSE));

        gradingService.grade(answerId);

        assertThat(reload(answerId).getStatus()).isEqualTo(AnswerStatus.FAILED);
        assertThat(feedbackRepository.findByAnswerId(answerId)).isEmpty();
    }

    @Test
    void 점수_계산이_실패해도_FAILED가_된다() {
        Long answerId = createAnswer("답변", false);
        // 기준에 없는 code (검증을 통과했다고 가정한 계산기에서 예외)
        TechnicalGradingResult invalid = new TechnicalGradingResult(
                List.of(new KeyPointJudgement("KP9", Coverage.FULL, "근거")),
                List.of(), List.of(), List.of(), List.of(), false);
        when(technicalGrader.grade(any(), anyString()))
                .thenReturn(new TechnicalGrading(invalid, "technical-v1", "gpt-5-mini"));

        gradingService.grade(answerId);

        assertThat(reload(answerId).getStatus()).isEqualTo(AnswerStatus.FAILED);
    }

    @Test
    void GRADING이_아닌_답변은_채점하지_않는다() {
        Long answerId = createAnswer(null, false);   // PENDING

        gradingService.grade(answerId);

        verify(technicalGrader, never()).grade(any(), any());
        assertThat(reload(answerId).getStatus()).isEqualTo(AnswerStatus.PENDING);
    }

    @Test
    void 출제_후_비활성화된_질문도_채점한다() {
        Long answerId = createAnswer("답변", true);
        when(technicalGrader.grade(any(), anyString())).thenReturn(grading(Coverage.FULL, Coverage.FULL));

        gradingService.grade(answerId);

        assertThat(reload(answerId).getStatus()).isEqualTo(AnswerStatus.COMPLETED);
        assertThat(reload(answerId).getScore()).isEqualTo(100);
    }

    @Test
    void markFailed는_GRADING인_답변만_FAILED로_바꾼다() {
        Long grading = createAnswer("답변", false);
        Long pending = createAnswer(null, false);

        gradingService.markFailed(grading);
        gradingService.markFailed(pending);

        assertThat(reload(grading).getStatus()).isEqualTo(AnswerStatus.FAILED);
        assertThat(reload(pending).getStatus()).isEqualTo(AnswerStatus.PENDING);
    }

    @Test
    void 메인_답변_채점이_끝나면_빠진_KP의_꼬리_질문이_PENDING으로_출제된다() {
        Long answerId = createAnswerWithFollowUps(false);
        when(technicalGrader.grade(any(), anyString())).thenReturn(grading(Coverage.FULL, Coverage.NONE));

        gradingService.grade(answerId);

        InterviewAnswer followUp = followUpOf(answerId).orElseThrow();
        assertThat(followUp.getQuestion().getContent()).isEqualTo("N+1은 어떻게 해결하나요?");
        assertThat(followUp.getStatus()).isEqualTo(AnswerStatus.PENDING);
        assertThat(followUp.getQuestionOrder()).isEqualTo(1);
        assertThat(followUp.getFollowUpSeq()).isEqualTo(1);
    }

    @Test
    void 빠진_KP가_없으면_조건_없는_꼬리_질문이_출제된다() {
        Long answerId = createAnswerWithFollowUps(false);
        when(technicalGrader.grade(any(), anyString())).thenReturn(grading(Coverage.FULL, Coverage.FULL));

        gradingService.grade(answerId);

        assertThat(followUpOf(answerId).orElseThrow().getQuestion().getContent()).isEqualTo("페치 조인의 한계는?");
    }

    @Test
    void 조작_시도로_판정되면_꼬리_질문을_출제하지_않는다() {
        Long answerId = createAnswerWithFollowUps(false);
        when(technicalGrader.grade(any(), anyString())).thenReturn(grading(Coverage.FULL, Coverage.NONE, true));

        gradingService.grade(answerId);

        assertThat(reload(answerId).getStatus()).isEqualTo(AnswerStatus.COMPLETED);
        assertThat(followUpOf(answerId)).isEmpty();
    }

    @Test
    void 채점_중_면접이_중단되면_꼬리_질문을_출제하지_않는다() {
        Long answerId = createAnswerWithFollowUps(true);
        when(technicalGrader.grade(any(), anyString())).thenReturn(grading(Coverage.FULL, Coverage.NONE));

        gradingService.grade(answerId);

        assertThat(reload(answerId).getStatus()).isEqualTo(AnswerStatus.COMPLETED);
        assertThat(followUpOf(answerId)).isEmpty();
    }

    @Test
    void 꼬리_답변도_같은_방식으로_채점하고_다시_꼬리_질문을_내지_않는다() {
        Long answerId = createAnswerWithFollowUps(false);
        when(technicalGrader.grade(any(), anyString())).thenReturn(grading(Coverage.FULL, Coverage.NONE));
        gradingService.grade(answerId);
        Long followUpId = followUpOf(answerId).orElseThrow().getId();
        new TransactionTemplate(transactionManager).executeWithoutResult(status ->
                answerRepository.findById(followUpId).orElseThrow().submit("엔티티 그래프나 페치 조인을 씁니다"));

        gradingService.grade(followUpId);

        InterviewAnswer followUp = reload(followUpId);
        assertThat(followUp.getStatus()).isEqualTo(AnswerStatus.COMPLETED);
        assertThat(followUp.getScore()).isEqualTo(60);   // 60 × 1.0 + 40 × 0
        assertThat(feedbackRepository.findByAnswerId(followUpId)).isPresent();
        assertThat(followUpOf(followUpId)).isEmpty();
    }

    @Test
    void 면접을_끝낸_뒤_마지막_답변_채점이_끝나면_총점을_계산하고_면접을_완료한다() {
        Long answerId = gradingSessionWithLastAnswerGrading();
        assertThat(sessionOf(answerId).getStatus()).isEqualTo(SessionStatus.GRADING);
        when(technicalGrader.grade(any(), anyString())).thenReturn(grading(Coverage.FULL, Coverage.FULL));

        gradingService.grade(answerId);

        InterviewSession session = sessionOf(answerId);
        assertThat(session.getStatus()).isEqualTo(SessionStatus.COMPLETED);
        assertThat(session.getTotalScore()).isEqualTo(85);   // (70 + 100) / 2
        assertThat(session.getCompletedAt()).isNotNull();
    }

    @Test
    void 면접을_끝낸_뒤_채점에_실패하면_면접은_GRADING에_남는다() {
        Long answerId = gradingSessionWithLastAnswerGrading();
        when(technicalGrader.grade(any(), anyString()))
                .thenThrow(new BusinessException(ErrorCode.AI_INVALID_RESPONSE));

        gradingService.grade(answerId);

        assertThat(reload(answerId).getStatus()).isEqualTo(AnswerStatus.FAILED);
        assertThat(sessionOf(answerId).getStatus()).isEqualTo(SessionStatus.GRADING);
        assertThat(sessionOf(answerId).getTotalScore()).isNull();
    }
}
