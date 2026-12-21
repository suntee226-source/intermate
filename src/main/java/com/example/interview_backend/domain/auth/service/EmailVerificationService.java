package com.example.interview_backend.domain.auth.service;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.common.util.HashUtils;
import com.example.interview_backend.domain.auth.entity.EmailVerification;
import com.example.interview_backend.domain.auth.entity.VerificationPurpose;
import com.example.interview_backend.domain.auth.mail.VerificationMailSender;
import com.example.interview_backend.domain.auth.repository.EmailVerificationRepository;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.member.repository.MemberRepository;
import com.example.interview_backend.security.email.EmailVerificationProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

import static com.example.interview_backend.common.error.ErrorCode.VERIFICATION_CODE_NOT_FOUND;

@Service
@RequiredArgsConstructor
public class EmailVerificationService {

    private final EmailVerificationRepository emailVerificationRepository;
    private final MemberRepository memberRepository;
    private final VerificationCodeGenerator codeGenerator;
    private final VerificationMailSender mailSender;
    private final EmailVerificationProperties properties;

    /** 회원가입용 코드. 이미 가입된 이메일이면 409 */
    @Transactional
    public void send(String rawEmail) {
        String email = normalize(rawEmail);

        if (memberRepository.existsLoginAccountByEmail(email)) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }
        String code = issue(email, VerificationPurpose.SIGNUP, Instant.now());
        mailSender.sendVerificationCode(email, code, VerificationPurpose.SIGNUP);
    }

    /**
     * 비밀번호 재설정용 코드 (#97).
     * 재설정할 수 있는 계정(이메일 가입 + 활성)일 때만 메일을 보내고, 아니어도 똑같이 성공으로 끝낸다.
     * 인증 기록은 계정이 없어도 남겨 재발송 쿨다운 응답이 같도록 한다. 코드가 메일로 나가지 않으므로 인증될 수 없다.
     */
    @Transactional
    public void sendPasswordReset(String rawEmail) {
        String email = normalize(rawEmail);

        String code = issue(email, VerificationPurpose.PASSWORD_RESET, Instant.now());
        boolean resettable = memberRepository.findLoginAccountByEmail(email)
                .filter(Member::isActive)
                .isPresent();
        if (resettable) {
            mailSender.sendVerificationCode(email, code, VerificationPurpose.PASSWORD_RESET);
        }
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public void verify(String rawEmail, String code) {
        verify(rawEmail, code, VerificationPurpose.SIGNUP);
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public void verifyPasswordReset(String rawEmail, String code) {
        verify(rawEmail, code, VerificationPurpose.PASSWORD_RESET);
    }

    private void verify(String rawEmail, String code, VerificationPurpose purpose) {
        String email = normalize(rawEmail);
        EmailVerification v = emailVerificationRepository.findTopByEmailAndPurposeOrderByIdDesc(email, purpose)
                .orElseThrow(() -> new BusinessException(VERIFICATION_CODE_NOT_FOUND));
        v.verify(HashUtils.sha256Hex(code), Instant.now(), properties.maxAttempts());
    }

    /** 쿨다운을 확인하고 새 코드를 저장한 뒤 평문 코드를 돌려준다 */
    private String issue(String email, VerificationPurpose purpose, Instant now) {
        emailVerificationRepository.findTopByEmailAndPurposeOrderByIdDesc(email, purpose)
                .filter(latest -> latest.isInResendCooldown(now, properties.resendCooldown()))
                .ifPresent(latest -> {
                    throw new BusinessException(ErrorCode.EMAIL_SEND_TOO_FREQUENT);
                });

        String code = codeGenerator.generate();
        emailVerificationRepository.save(
                EmailVerification.issue(email, purpose, HashUtils.sha256Hex(code), now.plus(properties.codeTtl())));
        return code;
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
