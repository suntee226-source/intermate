package com.example.interview_backend.domain.member.service;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.domain.auth.entity.EmailVerification;
import com.example.interview_backend.domain.auth.entity.VerificationPurpose;
import com.example.interview_backend.domain.auth.repository.EmailVerificationRepository;
import com.example.interview_backend.domain.member.dto.SignupRequest;
import com.example.interview_backend.domain.member.dto.SignupResponse;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.member.entity.NicknamePolicy;
import com.example.interview_backend.domain.member.entity.PasswordPolicy;
import com.example.interview_backend.domain.member.repository.MemberRepository;
import com.example.interview_backend.security.email.EmailVerificationProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class MemberSignupService {
    private final MemberRepository memberRepository;
    private final NicknameTagAllocator nicknameTagAllocator;
    private final EmailVerificationRepository emailVerificationRepository;

    private final EmailVerificationProperties properties;
    private final BCryptPasswordEncoder passwordEncoder;

    @Transactional
    public SignupResponse signupMember(SignupRequest request) {
        NicknamePolicy.validate(request.nickname());
        PasswordPolicy.validate(request.password());

        String email = normalize(request.email());
        Instant now = Instant.now();

        if (memberRepository.existsLoginAccountByEmail(email)) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }
        EmailVerification emailVerification = emailVerificationRepository
                .findTopByEmailAndPurposeOrderByIdDesc(email, VerificationPurpose.SIGNUP)
                .filter(ev -> ev.isUsable(now, properties.verifiedTtl()))
                .orElseThrow(() -> new BusinessException(ErrorCode.EMAIL_NOT_VERIFIED));
        emailVerification.consume(now);

        // 닉네임은 중복을 허용한다. 같은 닉네임끼리는 태그로 구분한다
        String nickname = request.nickname();
        Member member = memberRepository.save(Member.createLocal(email, passwordEncoder.encode(request.password()),
                nickname, nicknameTagAllocator.allocate(nickname), emailVerification.getVerifiedAt()));

        return SignupResponse.from(member);
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
