package com.example.interview_backend.domain.interview.repository;

import com.example.interview_backend.domain.interview.dto.SessionProgress;
import com.example.interview_backend.domain.interview.entity.InterviewAnswer;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface InterviewAnswerRepository extends JpaRepository<InterviewAnswer, Long> {

    // 제출·조회 시 본인 확인과 면접 상태 확인을 위해 세션을 함께 조회한다
    @EntityGraph(attributePaths = "session")
    Optional<InterviewAnswer> findWithSessionById(Long id);

    // 메인 답변에 출제된 꼬리 답변. 메인 답변당 하나다
    @EntityGraph(attributePaths = "question")
    Optional<InterviewAnswer> findWithQuestionByParentAnswerId(Long parentAnswerId);

    // 목록의 진행률. 세션마다 조회하지 않고 한 번에 집계하며, 꼬리 질문은 세지 않는다
    @Query("""
            select new com.example.interview_backend.domain.interview.dto.SessionProgress(
                   a.session.id,
                   count(a),
                   sum(case when a.status = com.example.interview_backend.domain.interview.entity.AnswerStatus.COMPLETED
                            then 1L else 0L end))
            from InterviewAnswer a
            where a.session.id in :sessionIds and a.followUpSeq = 0
            group by a.session.id
            """)
    List<SessionProgress> findProgressBySessionIds(@Param("sessionIds") Collection<Long> sessionIds);
}
