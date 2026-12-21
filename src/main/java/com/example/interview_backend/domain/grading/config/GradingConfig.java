package com.example.interview_backend.domain.grading.config;

import com.example.interview_backend.domain.grading.ScoringProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
@EnableConfigurationProperties(ScoringProperties.class)
public class GradingConfig {

    /**
     * 채점 전용 스레드 풀. 스레드 수가 동시에 나가는 AI 요청 수의 상한이 된다 (Rate Limit 보호).
     * 큐까지 가득 차면 TaskRejectedException을 던지고, 답변은 FAILED가 된다.
     */
    @Bean
    public ThreadPoolTaskExecutor gradingExecutor(
            @Value("${grading.executor.pool-size:4}") int poolSize,
            @Value("${grading.executor.queue-capacity:100}") int queueCapacity,
            @Value("${grading.executor.await-termination-seconds:90}") int awaitTerminationSeconds
    ) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setThreadNamePrefix("grading-");
        executor.setCorePoolSize(poolSize);
        executor.setMaxPoolSize(poolSize);
        executor.setQueueCapacity(queueCapacity);
        // 종료 시 진행 중인 채점을 기다려 답변이 GRADING에 남는 경우를 줄인다
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(awaitTerminationSeconds);
        executor.initialize();
        return executor;
    }
}
