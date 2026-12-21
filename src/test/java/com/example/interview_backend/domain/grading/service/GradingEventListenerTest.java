package com.example.interview_backend.domain.grading.service;

import com.example.interview_backend.domain.interview.event.AnswerSubmittedEvent;
import org.junit.jupiter.api.Test;
import org.springframework.core.task.SyncTaskExecutor;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class GradingEventListenerTest {

    private final AnswerGradingService gradingService = mock(AnswerGradingService.class);

    @Test
    void 제출된_답변을_채점_스레드_풀에서_채점한다() {
        GradingEventListener listener = new GradingEventListener(gradingService, new SyncTaskExecutor());

        listener.onAnswerSubmitted(new AnswerSubmittedEvent(1L));

        verify(gradingService).grade(1L);
        verify(gradingService, never()).markFailed(1L);
    }

    @Test
    void 대기열이_가득_차면_답변을_FAILED로_바꾼다() {
        TaskExecutor rejecting = task -> {
            throw new TaskRejectedException("queue full");
        };
        GradingEventListener listener = new GradingEventListener(gradingService, rejecting);

        listener.onAnswerSubmitted(new AnswerSubmittedEvent(1L));

        verify(gradingService).markFailed(1L);
        verify(gradingService, never()).grade(1L);
    }
}
