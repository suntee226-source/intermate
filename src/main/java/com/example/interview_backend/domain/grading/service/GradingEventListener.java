package com.example.interview_backend.domain.grading.service;

import com.example.interview_backend.domain.interview.event.AnswerSubmittedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 답변 제출이 커밋된 뒤 채점을 전용 스레드 풀에 맡긴다.
 * 커밋 전에 시작하면 채점 스레드가 아직 GRADING이 아닌 답변을 읽을 수 있어 AFTER_COMMIT에서 시작한다.
 */
@Slf4j
@Component
public class GradingEventListener {

    private final AnswerGradingService gradingService;
    private final TaskExecutor gradingExecutor;

    public GradingEventListener(AnswerGradingService gradingService,
                                @Qualifier("gradingExecutor") TaskExecutor gradingExecutor) {
        this.gradingService = gradingService;
        this.gradingExecutor = gradingExecutor;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onAnswerSubmitted(AnswerSubmittedEvent event) {
        Long answerId = event.answerId();
        try {
            gradingExecutor.execute(() -> gradingService.grade(answerId));
        } catch (TaskRejectedException e) {
            // 대기 큐까지 가득 찬 경우. GRADING에 남겨 두지 않고 다시 제출할 수 있게 한다
            log.warn("채점 대기열이 가득 차 채점을 시작하지 못했습니다 (answerId={})", answerId);
            gradingService.markFailed(answerId);
        }
    }
}
