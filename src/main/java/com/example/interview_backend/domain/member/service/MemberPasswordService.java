package com.example.interview_backend.domain.member.service;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.common.util.HashUtils;
import com.example.interview_backend.domain.auth.dto.AuthTokens;
import com.example.interview_backend.domain.auth.entity.EmailVerification;
import com.example.interview_backend.domain.auth.entity.LoginSession;
import com.example.interview_backend.domain.auth.entity.VerificationPurpose;
import com.example.interview_backend.domain.auth.repository.EmailVerificationRepository;
import com.example.interview_backend.domain.auth.service.AuthTokenService;
import com.example.interview_backend.domain.auth.service.LoginSessionService;
import com.example.interview_backend.domain.member.dto.PasswordChangeRequest;
import com.example.interview_backend.domain.member.dto.PasswordResetRequest;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.member.entity.PasswordPolicy;
import com.example.interview_backend.domain.member.repository.MemberRepository;
import com.example.interview_backend.security.ClientInfo;
import com.example.interview_backend.security.email.EmailVerificationProperties;
import com.example.interview_backend.security.login.LoginAttemptLimiter;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

/**
 * 비밀번호 재설정(로그인 전)과 변경(로그인 후) (#97).
 * 둘 다 비밀번호를 바꾸면 securityVersion 이 올라 모든 기기의 로그인 세션이 끊긴다.
 */
@Service
@RequiredArgsConstructor
public class MemberPasswordService {

    private final MemberRepository memberRepository;
    private final EmailVerificationRepository emailVerificationRepository;
    private final EmailVerificationProperties verificationProperties;
    private final BCryptPasswordEncoder passwordEncoder;
    private final LoginAttemptLimiter loginAttemptLimiter;
    private final LoginSessionService loginSessionService;
    private final AuthTokenService authTokenService;

    /** 이메일 인증을 마친 뒤 새 비밀번호를 설정한다. 새로 로그인해야 한다 */
    @Transactional(noRollbackFor = BusinessException.class)
    public void reset(PasswordResetRequest request) {
        PasswordPolicy.validate(request.newPassword());

        String email = request.email().trim().toLowerCase(Locale.ROOT);
        Instant now = Instant.now();

        EmailVerification verification = emailVerificationRepository
                .findTopByEmailAndPurposeOrderByIdDesc(email, VerificationPurpose.PASSWORD_RESET)
                .orElseThrow(() -> new BusinessException(ErrorCode.EMAIL_NOT_VERIFIED));
        // 코드가 틀려 늘어난 시도 횟수는 커밋돼야 하므로 noRollbackFor 를 둔다
        verification.consumeWithCode(HashUtils.sha256Hex(request.code()), now,
                verificationProperties.verifiedTtl(), verificationProperties.maxAttempts());

        // 메일은 활성 이메일 계정에만 보내므로 보통 여기서 걸리지 않는다. 그 사이 탈퇴·정지된 경우
        Member member = memberRepository.findLoginAccountByEmail(email)
                .filter(Member::isActive)
                .orElseThrow(() -> new BusinessException(ErrorCode.EMAIL_NOT_VERIFIED));

        member.changePassword(passwordEncoder.encode(request.newPassword()));
        loginAttemptLimiter.clearAccount(email);
    }

    /**
     * 현재 비밀번호를 확인하고 바꾼다. 다른 기기는 로그아웃되고, 요청한 기기에는 새 토큰을 발급해 로그인을 유지한다.
     * 탈취한 access token 으로 현재 비밀번호를 무차별 대입하지 못하도록 틀린 시도는 로그인 실패 제한에 센다.
     */
    @Transactional
    public AuthTokens change(Long memberId, PasswordChangeRequest request, ClientInfo clientInfo) {
        Member member = memberRepository.findByIdForUpdate(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
        if (member.getPasswordHash() == null) {
            throw new BusinessException(ErrorCode.PASSWORD_NOT_SET);
        }
        PasswordPolicy.validate(request.newPassword());

        String email = member.getEmail();
        String ip = clientInfo.ip();
        Instant now = Instant.now();
        loginAttemptLimiter.checkAllowed(email, ip, now);
        if (!passwordEncoder.matches(request.currentPassword(), member.getPasswordHash())) {
            loginAttemptLimiter.recordFailure(email, ip, now);
            throw new BusinessException(ErrorCode.INVALID_CURRENT_PASSWORD);
        }
        loginAttemptLimiter.recordSuccess(email, ip);

        if (passwordEncoder.matches(request.newPassword(), member.getPasswordHash())) {
            throw new BusinessException(ErrorCode.SAME_AS_CURRENT_PASSWORD);
        }

        member.changePassword(passwordEncoder.encode(request.newPassword()));
        LoginSession session = loginSessionService.create(member, clientInfo);
        return authTokenService.issue(member, session);
    }
}
