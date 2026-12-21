package com.example.interview_backend.domain.interview.repository;

import com.example.interview_backend.domain.interview.entity.InterviewSession;
import com.example.interview_backend.domain.interview.entity.SessionStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface InterviewSessionRepository extends JpaRepository<InterviewSession, Long> {

    // 내 면접 목록. 같은 시각에 만들어진 세션은 id 로 순서를 고정하고, 목록에 쓰는 카테고리는 함께 조회한다
    @EntityGraph(attributePaths = "category")
    Page<InterviewSession> findByMemberIdOrderByCreatedAtDescIdDesc(Long memberId, Pageable pageable);

    @EntityGraph(attributePaths = "category")
    Page<InterviewSession> findByMemberIdAndStatusOrderByCreatedAtDescIdDesc(Long memberId, SessionStatus status,
                                                                             Pageable pageable);

    // 기록 비교 후보: 같은 카테고리의 내 면접 중 기준 면접을 뺀 목록
    @EntityGraph(attributePaths = "category")
    Page<InterviewSession> findByMemberIdAndCategoryIdAndStatusAndIdNotOrderByCreatedAtDescIdDesc(
            Long memberId, Long categoryId, SessionStatus status, Long excludedId, Pageable pageable);

    // 면접 상세. 답변과 질문을 질문 순서대로 한 번에 조회한다
    @EntityGraph(attributePaths = {"answers", "answers.question"})
    Optional<InterviewSession> findWithAnswersById(Long id);

    boolean existsByMemberIdAndStatus(Long memberId, SessionStatus status);

    // 면접 완료와 채점 결과 저장이 겹쳐 마지막 채점을 놓치지 않도록 세션 행을 잠근다.
    // 답변을 읽기 전에 먼저 잠가야 다른 트랜잭션이 커밋한 최신 답변 상태를 읽는다
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from InterviewSession s where s.id = :id")
    Optional<InterviewSession> findByIdForUpdate(@Param("id") Long id);

    // 관리자 회원 상세용 상태별 면접 수·평균 점수·마지막 면접 시각 (#79)
    @Query("""
            select s.status as status, count(s) as count, avg(s.totalScore) as averageScore,
                   max(s.createdAt) as lastCreatedAt
            from InterviewSession s
            where s.member.id = :memberId
            group by s.status
            """)
    List<StatusStat> statsByStatusForMember(@Param("memberId") Long memberId);

    interface StatusStat {
        SessionStatus getStatus();

        long getCount();

        Double getAverageScore();

        Instant getLastCreatedAt();
    }
}
