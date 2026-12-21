package com.example.interview_backend.domain.auth.cleanup;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthCleanupSchedulerTest {

    @Mock
    AuthCleanupService cleanupService;

    @InjectMocks
    AuthCleanupScheduler scheduler;

    @Test
    void 실행하면_현재_시각으로_정리를_요청한다() {
        when(cleanupService.cleanup(any(Instant.class))).thenReturn(new AuthCleanupResult(1, 2, 3));

        scheduler.run();

        verify(cleanupService, times(1)).cleanup(any(Instant.class));
    }

    @Test
    void 정리가_실패해도_예외를_밖으로_던지지_않는다() {
        when(cleanupService.cleanup(any(Instant.class))).thenThrow(new IllegalStateException("db down"));

        assertThatCode(scheduler::run).doesNotThrowAnyException();
    }
}
