package com.example.interview_backend.domain.question.repository;

import com.example.interview_backend.domain.question.QuestionDifficulty;

import java.util.List;

/**
 * {@link QuestionRepository} 의 커스텀 프래그먼트: 유사 질문 후보 조회 (#79).
 * 키워드 수만큼 조건이 늘어나는 동적 쿼리라 @Query 로 쓸 수 없어 {@link SimilarQuestionQueryImpl} 에서 직접 만든다.
 */
public interface SimilarQuestionQuery {

    /**
     * 내용에 키워드가 많이 걸린 질문부터 최대 limit 개. 키워드가 없으면 빈 목록.
     * 메인·꼬리, 활성·비활성 질문을 모두 본다 (검수 중인 질문과 겹치는 것도 중복이다).
     */
    List<SimilarQuestionCandidate> findSimilarCandidates(List<String> keywords, int limit);

    record SimilarQuestionCandidate(
            Long id,
            String content,
            QuestionDifficulty difficulty,
            boolean active,
            Long parentQuestionId,
            Long categoryId,
            String categoryName
    ) {
    }
}
