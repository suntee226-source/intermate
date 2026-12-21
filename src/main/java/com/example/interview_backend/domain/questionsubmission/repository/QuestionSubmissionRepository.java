package com.example.interview_backend.domain.questionsubmission.repository;

import com.example.interview_backend.domain.questionsubmission.entity.QuestionSubmission;
import com.example.interview_backend.domain.questionsubmission.entity.QuestionSubmissionStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface QuestionSubmissionRepository extends JpaRepository<QuestionSubmission, Long> {

    // 내 건의 목록. 같은 시각에 제출된 건의는 id 로 순서를 고정한다
    @EntityGraph(attributePaths = "category")
    Page<QuestionSubmission> findByMemberIdOrderByCreatedAtDescIdDesc(Long memberId, Pageable pageable);

    // 관리자 건의 목록. status 가 null 이면 전체
    @EntityGraph(attributePaths = {"category", "member"})
    @Query(value = """
            select s from QuestionSubmission s
            where (:status is null or s.status = :status)
            order by s.createdAt desc, s.id desc
            """,
            countQuery = "select count(s) from QuestionSubmission s where (:status is null or s.status = :status)")
    Page<QuestionSubmission> findForAdmin(@Param("status") QuestionSubmissionStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"category", "member", "reviewer"})
    @Query("select s from QuestionSubmission s where s.id = :id")
    Optional<QuestionSubmission> findDetailById(@Param("id") Long id);

    // 승인·반려·취소가 겹쳐 한 건의가 두 번 처리되지 않도록 건의 행을 잠근다
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from QuestionSubmission s where s.id = :id")
    Optional<QuestionSubmission> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            select s.status as status, count(s) as count
            from QuestionSubmission s
            where s.member.id = :memberId
            group by s.status
            """)
    List<StatusCount> countByStatusForMember(@Param("memberId") Long memberId);

    interface StatusCount {
        QuestionSubmissionStatus getStatus();

        long getCount();
    }
}
