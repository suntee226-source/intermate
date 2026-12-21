package com.example.interview_backend.domain.grading.service;

import com.example.interview_backend.domain.grading.FollowUpSelector;
import com.example.interview_backend.domain.grading.JudgementsJsonConverter;
import com.example.interview_backend.domain.grading.ScoreCalculator;
import com.example.interview_backend.domain.grading.ScoringProperties;
import com.example.interview_backend.domain.grading.SessionScoreCalculator;
import com.example.interview_backend.domain.grading.TechnicalGrader;
import com.example.interview_backend.domain.grading.dto.TechnicalGrading;
import com.example.interview_backend.domain.grading.dto.TechnicalGradingResult;
import com.example.interview_backend.domain.interview.entity.AiFeedback;
import com.example.interview_backend.domain.interview.entity.AnswerStatus;
import com.example.interview_backend.domain.interview.entity.InterviewAnswer;
import com.example.interview_backend.domain.interview.entity.InterviewSession;
import com.example.interview_backend.domain.interview.entity.SessionStatus;
import com.example.interview_backend.domain.interview.repository.AiFeedbackRepository;
import com.example.interview_backend.domain.interview.repository.InterviewAnswerRepository;
import com.example.interview_backend.domain.interview.repository.InterviewSessionRepository;
import com.example.interview_backend.domain.question.Question;
import com.example.interview_backend.domain.question.repository.QuestionRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

/**
 * 제출된 답변 하나를 채점한다. 비동기 스레드에서 호출된다.
 * <p>
 * AI 호출은 수십 초가 걸릴 수 있으므로 그동안 DB 트랜잭션·커넥션을 잡지 않도록
 * 조회(트랜잭션) → AI 호출·점수 계산(트랜잭션 없음) → 저장(트랜잭션)으로 나눈다.
 * 어떤 예외가 나도 답변이 GRADING에 남지 않도록 FAILED로 바꾼다.
 * <p>
 * 메인 답변 채점이 끝나면 같은 트랜잭션에서 꼬리 질문을 고르고 꼬리 답변(PENDING)을 추가한다.
 * 면접을 끝낸 뒤(GRADING) 마지막 답변 채점이 끝나면 같은 트랜잭션에서 총점을 계산해 면접을 COMPLETED로 바꾼다.
 */
@Slf4j
@Service
public class AnswerGradingService {

    private static final String FEEDBACK_DELIMITER = "\n";

    private final InterviewAnswerRepository answerRepository;
    private final InterviewSessionRepository sessionRepository;
    private final QuestionRepository questionRepository;
    private final AiFeedbackRepository feedbackRepository;
    private final TechnicalGrader technicalGrader;
    private final ScoreCalculator scoreCalculator;
    private final ScoringProperties scoringProperties;
    private final SessionScoreCalculator sessionScoreCalculator;
    private final JudgementsJsonConverter judgementsJsonConverter;
    private final TransactionTemplate transactionTemplate;
    private final TransactionTemplate readOnlyTransactionTemplate;

    public AnswerGradingService(InterviewAnswerRepository answerRepository,
                                InterviewSessionRepository sessionRepository,
                                QuestionRepository questionRepository,
                                AiFeedbackRepository feedbackRepository,
                                TechnicalGrader technicalGrader,
                                ScoreCalculator scoreCalculator,
                                ScoringProperties scoringProperties,
                                SessionScoreCalculator sessionScoreCalculator,
                                JudgementsJsonConverter judgementsJsonConverter,
                                PlatformTransactionManager transactionManager) {
        this.answerRepository = answerRepository;
        this.sessionRepository = sessionRepository;
        this.questionRepository = questionRepository;
        this.feedbackRepository = feedbackRepository;
        this.technicalGrader = technicalGrader;
        this.scoreCalculator = scoreCalculator;
        this.scoringProperties = scoringProperties;
        this.sessionScoreCalculator = sessionScoreCalculator;
        this.judgementsJsonConverter = judgementsJsonConverter;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.readOnlyTransactionTemplate = new TransactionTemplate(transactionManager);
        this.readOnlyTransactionTemplate.setReadOnly(true);
    }

    public void grade(Long answerId) {
        GradingTarget target = readOnlyTransactionTemplate.execute(status -> loadTarget(answerId));
        if (target == null) {
            log.info("채점할 답변이 아닙니다. 건너뜁니다 (answerId={})", answerId);
            return;
        }

        try {
            TechnicalGrading grading = technicalGrader.grade(target.question(), target.answerText());
            int score = scoreCalculator.calculate(grading.result(), target.question().getCriteria());
            transactionTemplate.executeWithoutResult(status -> saveResult(target.sessionId(), answerId, grading, score));
        } catch (RuntimeException e) {
            log.error("답변 채점 실패 (answerId={}): {}", answerId, e.getMessage(), e);
            markFailed(answerId);
        }
    }

    /**
     * 채점을 시작하지 못했거나 도중에 실패한 답변을 FAILED로 바꾼다. 사용자는 같은 답변을 다시 제출할 수 있다.
     */
    public void markFailed(Long answerId) {
        transactionTemplate.executeWithoutResult(status ->
                answerRepository.findById(answerId)
                        .filter(answer -> answer.getStatus() == AnswerStatus.GRADING)
                        .ifPresent(InterviewAnswer::fail));
    }

    private GradingTarget loadTarget(Long answerId) {
        InterviewAnswer answer = answerRepository.findById(answerId).orElse(null);
        if (answer == null || answer.getStatus() != AnswerStatus.GRADING) {
            return null;
        }
        // 트랜잭션 밖에서 기준을 읽으므로 criteria를 함께 조회해 둔다
        Question question = questionRepository.findForGradingById(answer.getQuestion().getId())
                .orElseThrow(() -> new IllegalStateException("답변의 질문이 없습니다: " + answerId));
        return new GradingTarget(answer.getSession().getId(), question, answer.getAnswerText());
    }

    private void saveResult(Long sessionId, Long answerId, TechnicalGrading grading, int score) {
        // 면접 완료 요청이나 같은 면접의 다른 채점과 겹쳐 마지막 채점을 놓치지 않도록 답변을 읽기 전에 세션 행을 잠근다
        sessionRepository.findByIdForUpdate(sessionId);
        InterviewAnswer answer = answerRepository.findById(answerId)
                .orElseThrow(() -> new IllegalStateException("채점 중 답변이 삭제되었습니다: " + answerId));
        if (answer.getStatus() != AnswerStatus.GRADING) {
            // AI 호출 사이에 다른 채점이 먼저 끝난 경우. 결과를 덮어쓰지 않는다
            log.warn("이미 처리된 답변이라 채점 결과를 저장하지 않습니다 (answerId={}, status={})",
                    answerId, answer.getStatus());
            return;
        }

        TechnicalGradingResult result = grading.result();
        answer.complete(score);
        feedbackRepository.save(AiFeedback.create(
                answer,
                judgementsJsonConverter.toJson(result),
                join(result.strengths()),
                join(result.improvements()),
                result.manipulationAttempt(),
                scoringProperties.getPolicyVersion(),
                grading.promptVersion(),
                grading.model()));

        addFollowUpIfNeeded(answer, result);
        if (answer.getSession().finishIfAllGraded(sessionScoreCalculator)) {
            log.info("남은 채점이 모두 끝나 면접을 완료했습니다 (sessionId={})", sessionId);
        }
    }

    private void addFollowUpIfNeeded(InterviewAnswer answer, TechnicalGradingResult result) {
        // 조작 시도로 판정된 답변은 KP 판정을 믿을 수 없고, 꼬리 답변에는 다시 꼬리 질문을 달지 않는다
        if (result.manipulationAttempt() || answer.isFollowUp()) {
            return;
        }
        InterviewSession session = answer.getSession();
        if (session.getStatus() != SessionStatus.IN_PROGRESS) {
            return;
        }
        FollowUpSelector.select(answer.getQuestion().getFollowUps(), result.keyPoints())
                .ifPresent(followUp -> session.addFollowUp(answer, followUp));
    }

    private static String join(List<String> lines) {
        return String.join(FEEDBACK_DELIMITER, lines);
    }

    private record GradingTarget(Long sessionId, Question question, String answerText) {
    }
}
