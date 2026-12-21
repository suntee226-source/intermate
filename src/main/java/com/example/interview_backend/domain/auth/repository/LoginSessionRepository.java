package com.example.interview_backend.domain.auth.repository;

import com.example.interview_backend.domain.auth.entity.LoginSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface LoginSessionRepository extends JpaRepository<LoginSession, String> {

    @Query("select s from LoginSession s join fetch s.member where s.id = :id")
    Optional<LoginSession> findWithMemberById(@Param("id") String id);

    /** 만료되었거나 폐기된 지 threshold 가 지난 세션을 삭제한다. 소속 refresh 토큰을 먼저 지워야 한다. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from LoginSession s where s.expiresAt < :threshold or s.revokedAt < :threshold")
    int deleteStale(@Param("threshold") Instant threshold);
}
