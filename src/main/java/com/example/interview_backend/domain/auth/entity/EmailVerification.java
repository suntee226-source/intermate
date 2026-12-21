package com.example.interview_backend.domain.auth.entity;

import com.example.interview_backend.common.entity.BaseTimeEntity;
import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.common.util.HashUtils;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.Instant;

@Entity
@Table(name = "email_verifications",
        indexes = @Index(name = "idx_email_verifications_email_purpose", columnList = "email, purpose"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EmailVerification extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VerificationPurpose purpose;

    @Column(nullable = false, length = 64)
    private String codeHash;

    @Column(nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private int attemptCount = 0;

    private Instant verifiedAt;

    private Instant consumedAt;

    public static EmailVerification issue(String email, VerificationPurpose purpose, String codeHash,
                                          Instant expiresAt) {
        EmailVerification emailVerification = new EmailVerification();
        emailVerification.email = email;
        emailVerification.purpose = purpose;
        emailVerification.codeHash = codeHash;
        emailVerification.expiresAt = expiresAt;
        return emailVerification;
    }

    public boolean isExpired(Instant now) {
        return !now.isBefore(expiresAt);
    }

    public boolean isInResendCooldown(Instant now, Duration cooldown) {
        return getCreatedAt() != null && now.isBefore(getCreatedAt().plus(cooldown));
    }

    public boolean isVerified() {
        return verifiedAt != null;
    }

    public boolean isConsumed() {
        return consumedAt != null;
    }

    public void verify(String inputCodeHash, Instant now, int maxAttempts) {
        if (isVerified()) {
            return;
        }
        if (isExpired(now)) {
            throw new BusinessException(ErrorCode.VERIFICATION_CODE_EXPIRED);
        }
        if (attemptCount >= maxAttempts) {
            throw new BusinessException(ErrorCode.VERIFICATION_ATTEMPTS_EXCEEDED);
        }
        if (!HashUtils.matches(this.codeHash, inputCodeHash)) {
            this.attemptCount++;
            throw new BusinessException(ErrorCode.VERIFICATION_CODE_MISMATCH);
        }
        this.verifiedAt = now;
    }

    /** 인증을 마쳤고, 아직 쓰지 않았고, 인증 후 verifiedTtl 이 지나지 않았다 */
    public boolean isUsable(Instant now, Duration verifiedTtl) {
        return isVerified() && !isConsumed() && now.isBefore(verifiedAt.plus(verifiedTtl));
    }

    /**
     * 비밀번호 재설정처럼 인증 결과로 계정을 바꿀 때 쓴다. 인증한 사람만 쓸 수 있도록 코드를 한 번 더 확인한다.
     * 이메일만 받으면, 인증이 끝난 뒤 verifiedTtl 동안 이메일을 아는 누구나 비밀번호를 바꿀 수 있다.
     * 틀린 시도는 verify 와 같은 attemptCount 로 세서 코드 무차별 대입을 막는다.
     */
    public void consumeWithCode(String inputCodeHash, Instant now, Duration verifiedTtl, int maxAttempts) {
        if (!isUsable(now, verifiedTtl)) {
            throw new BusinessException(ErrorCode.EMAIL_NOT_VERIFIED);
        }
        if (attemptCount >= maxAttempts) {
            throw new BusinessException(ErrorCode.VERIFICATION_ATTEMPTS_EXCEEDED);
        }
        if (!HashUtils.matches(this.codeHash, inputCodeHash)) {
            this.attemptCount++;
            throw new BusinessException(ErrorCode.VERIFICATION_CODE_MISMATCH);
        }
        this.consumedAt = now;
    }

    public void consume(Instant now) {
        if (!isVerified() || isConsumed()) {
            throw new IllegalStateException("인증되지 않았거나 이미 사용된 이메일 인증입니다.");
        }
        this.consumedAt = now;
    }
}
