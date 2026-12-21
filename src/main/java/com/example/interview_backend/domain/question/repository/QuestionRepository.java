package com.example.interview_backend.domain.question.repository;

import com.example.interview_backend.domain.question.Question;
import com.example.interview_backend.domain.question.QuestionDifficulty;
import com.example.interview_backend.domain.question.QuestionType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

// 유사 질문 후보 조회(관리자)는 SimilarQuestionQuery 프래그먼트에 있다
public interface QuestionRepository extends JpaRepository<Question, Long>, SimilarQuestionQuery {

    @EntityGraph(attributePaths = "criteria")
    @Query("select q from Question q where q.id = :id and q.isActive = true")
    Optional<Question> findWithCriteriaById(@Param("id") Long id);

    // 채점용. 출제 후 비활성화된 질문도 이미 제출된 답변은 채점해야 하므로 활성 여부를 보지 않는다
    @EntityGraph(attributePaths = "criteria")
    @Query("select q from Question q where q.id = :id")
    Optional<Question> findForGradingById(@Param("id") Long id);

    @Query("""
            select q.id from Question q
            where q.category.id in :categoryIds
              and q.difficulty = :difficulty
              and q.type = :type
              and q.isActive = true
              and q.parent is null
            """)
    List<Long> findCandidateIds(@Param("categoryIds") Collection<Long> categoryIds,
                                @Param("difficulty") QuestionDifficulty difficulty,
                                @Param("type") QuestionType type);

    // 카테고리(자기 자신만)·난이도별 출제 후보 수. 조건은 findCandidateIds와 같아야 한다
    @Query("""
            select q.category.id as categoryId, q.difficulty as difficulty, count(q) as count
            from Question q
            where q.type = :type
              and q.isActive = true
              and q.parent is null
            group by q.category.id, q.difficulty
            """)
    List<CandidateCount> countCandidatesByCategoryAndDifficulty(@Param("type") QuestionType type);

    interface CandidateCount {
        Long getCategoryId();

        QuestionDifficulty getDifficulty();

        long getCount();
    }
}
