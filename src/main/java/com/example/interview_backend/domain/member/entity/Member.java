package com.example.interview_backend.domain.member.entity;

import com.example.interview_backend.common.entity.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "members",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_members_provider_provider_id",
                        columnNames = {"provider", "provider_id"}),
                // 닉네임은 중복을 허용하고 (닉네임, 태그) 조합으로 회원을 구분한다 (예: 개발자#0427)
                @UniqueConstraint(name = "uk_members_nickname_tag",
                        columnNames = {"nickname", "nickname_tag"})
        })
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
//@DynamicUpdate 컬럼 수 많아 지면 고려
public class Member extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String email;

    private String passwordHash;

    @Column(nullable = false)
    private String nickname;

    /** 같은 닉네임끼리 구분하는 4자리 숫자 태그 ("0000"~"9999") */
    @Column(nullable = false, length = NicknameTag.LENGTH)
    private String nicknameTag;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MemberRole role = MemberRole.USER;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MemberStatus status = MemberStatus.ACTIVE;

    @Enumerated(EnumType.STRING)
    private Provider provider;

    private String providerId;

    private String suspensionReason;

    private Instant nicknameChangedAt;

    @Column(nullable = false)
    private boolean nicknameOnboarded = true;

    private Instant withdrawnAt;

    private Instant emailVerifiedAt;

    @Column(nullable = false)
    private long securityVersion = 0L;

    public static Member createLocal(String email, String passwordHash, String nickname, String nicknameTag,
                                     Instant emailVerifiedAt) {
        Member member = new Member();
        member.email = email;
        member.passwordHash = passwordHash;
        member.nickname = nickname;
        member.nicknameTag = nicknameTag;
        member.role = MemberRole.USER;
        member.status = MemberStatus.ACTIVE;
        member.nicknameOnboarded = true;
        member.emailVerifiedAt = emailVerifiedAt;
        member.securityVersion = 0L;
        return member;
    }

    public static Member createSocial(Provider provider, String providerId, String temporaryNickname,
                                      String nicknameTag) {
        Member member = new Member();
        member.provider = provider;
        member.providerId = providerId;
        member.nickname = temporaryNickname;
        member.nicknameTag = nicknameTag;
        member.role = MemberRole.USER;
        member.status = MemberStatus.ACTIVE;
        member.nicknameOnboarded = false;
        member.securityVersion = 0L;
        return member;
    }

    /** 비밀번호를 바꾸고 securityVersion 을 올려 모든 기기의 로그인 세션을 끊는다 (#97) */
    public void changePassword(String newPasswordHash) {
        this.passwordHash = newPasswordHash;
        increaseSecurityVersion();
    }

    public void increaseSecurityVersion() {
        this.securityVersion++;
    }

    public boolean isActive() {
        return status == MemberStatus.ACTIVE;
    }
}
