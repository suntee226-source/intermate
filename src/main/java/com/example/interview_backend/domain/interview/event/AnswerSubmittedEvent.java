package com.example.interview_backend.domain.interview.event;

/**
 * 답변이 제출되어 GRADING 상태로 커밋되었음을 알린다. 커밋 후 비동기 채점을 시작하는 데 쓴다.
 */
public record AnswerSubmittedEvent(Long answerId) {
}
