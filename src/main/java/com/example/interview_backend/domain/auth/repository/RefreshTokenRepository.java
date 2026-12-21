package com.example.interview_backend.domain.auth.repository;

import com.example.interview_backend.domain.auth.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    @Query("""
            select r from RefreshToken r
            join fetch r.session s
            join fetch s.member
            where r.tokenHash = :tokenHash
            """)
    Optional<RefreshToken> findWithSessionByTokenHash(@Param("tokenHash") String tokenHash);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update RefreshToken r set r.revokedAt = :now
            where r.session.id = :sessionId and r.revokedAt is null
            """)
    int revokeAllBySessionId(@Param("sessionId") String sessionId, @Param("now") Instant now);

    /**
     * 만료된 토큰과, 폐기된 지 오래된 세션의 토큰을 삭제한다.
     * 폐기된 토큰은 세션이 살아 있는 동안 재사용 탐지에 쓰이므로 토큰의 revokedAt 만으로는 지우지 않는다.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            delete from RefreshToken r
            where r.expiresAt < :threshold
               or r.session.id in (select s.id from LoginSession s where s.revokedAt < :threshold)
            """)
    int deleteStale(@Param("threshold") Instant threshold);
}
