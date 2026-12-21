package com.example.interview_backend.domain.grading.prompt;

/**
 * 채점 요청 한 번에 보낼 프롬프트. 템플릿 변수는 모두 채워진 상태다.
 */
public record GradingPrompt(
        String system,
        String user,
        String version
) {
}
