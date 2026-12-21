package com.example.interview_backend.domain.mypage.repository;

import com.example.interview_backend.domain.interview.entity.AnswerStatus;
import com.example.interview_backend.domain.interview.entity.InterviewAnswer;
import com.example.interview_backend.domain.interview.entity.SessionStatus;
import com.example.interview_backend.domain.mypage.dto.CategoryStatRow;
import com.example.interview_backend.domain.mypage.dto.SummaryRow;
import com.example.interview_backend.domain.mypage.dto.WeakQuestionResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MyPageRepository extends Repository<InterviewAnswer, Long> {

    // 분야별 통계: 답변 단위로 집계
    @Query("""
        select new com.example.interview_backend.domain.mypage.dto.CategoryStatRow(
            c.id, c.name, p.name, avg(a.score), count(a),
            sum(case when a.score >= :maxScore then 1 else 0 end))
        from InterviewAnswer a
          join a.session s
          join a.question q
          join q.category c
          left join c.parent p
        where s.member.id = :memberId and a.status = :status
        group by c.id, c.name, p.name
        """)
    List<CategoryStatRow> findCategoryStats(@Param("memberId") Long memberId,
                                            @Param("status") AnswerStatus status,
                                            @Param("maxScore") int maxScore);

    // 만점이 아닌 답변 목록 (최신순)
    @Query("""
    select new com.example.interview_backend.domain.mypage.dto.WeakQuestionResponse(
        a.id, q.id, c.name, q.content, q.modelAnswer,
        a.answerText, a.score, f.improvements, a.createdAt)
    from InterviewAnswer a
      join a.session s
      join a.question q
      join q.category c
      left join AiFeedback f on f.answer = a
    where s.member.id = :memberId
      and a.status = :status
      and a.score < :maxScore
      and (:categoryId is null or c.id = :categoryId)
    order by a.createdAt desc
    """)
    List<WeakQuestionResponse> findWeakQuestions(@Param("memberId") Long memberId,
                                                 @Param("status") AnswerStatus status,
                                                 @Param("maxScore") int maxScore,
                                                 @Param("categoryId") Long categoryId,
                                                 Pageable pageable);

    // 요약: 완료한 면접 수, 총점 평균
    // 요약: 완료한 면접 수, 총점 평균, 최고 점수
    @Query("""
    select new com.example.interview_backend.domain.mypage.dto.SummaryRow(
        count(s),
        avg(s.totalScore),
        max(s.totalScore)
    )
    from InterviewSession s
    where s.member.id = :memberId and s.status = :status
    """)
    SummaryRow findSummary(
            @Param("memberId") Long memberId,
            @Param("status") SessionStatus status
    );


}