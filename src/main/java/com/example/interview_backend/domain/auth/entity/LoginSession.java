package com.example.interview_backend.domain.auth.entity;

import com.example.interview_backend.common.entity.BaseTimeEntity;
import com.example.interview_backend.domain.member.entity.Member;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Persistable;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "login_sessions", indexes = @Index(name = "idx_login_sessions_member", columnList = "member_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LoginSession extends BaseTimeEntity implements Persistable<String> {

    private static final int USER_AGENT_MAX_LENGTH = 512;

    @Id
    @Column(length = 36)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    /** IPv6 최대 45자 */
    @Column(length = 45)
    private String ip;

    @Column(length = USER_AGENT_MAX_LENGTH)
    private String userAgent;

    @Column(nullable = false)
    private Instant expiresAt;

    /** 세션 생성 시점의 Member.securityVersion */
    @Column(nullable = false)
    private long securityVersion;

    private Instant revokedAt;

    public static LoginSession create(Member member, String ip, String userAgent, Duration validity, Instant now) {
        LoginSession session = new LoginSession();
        session.id = UUID.randomUUID().toString();
        session.member = member;
        session.ip = ip;
        session.userAgent = truncate(userAgent);
        session.expiresAt = now.plus(validity);
        session.securityVersion = member.getSecurityVersion();
        return session;
    }

    public boolean isUsable(Instant now) {
        return revokedAt == null
                && now.isBefore(expiresAt)
                && securityVersion == member.getSecurityVersion()
                && member.isActive();
    }

    public void revoke(Instant now) {
        if (revokedAt == null) {
            revokedAt = now;
        }
    }
    
    @Override
    public boolean isNew() {
        return getCreatedAt() == null;
    }

    private static String truncate(String value) {
        if (value == null || value.length() <= USER_AGENT_MAX_LENGTH) {
            return value;
        }
        return value.substring(0, USER_AGENT_MAX_LENGTH);
    }
}
