package com.example.interview_backend.domain.member.service;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.domain.auth.dto.AuthTokens;
import com.example.interview_backend.domain.auth.entity.LoginSession;
import com.example.interview_backend.domain.auth.service.AuthTokenService;
import com.example.interview_backend.domain.auth.service.LoginSessionService;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.domain.member.dto.LoginRequest;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.member.repository.MemberRepository;
import com.example.interview_backend.security.ClientInfo;
import com.example.interview_backend.security.login.LoginAttemptLimiter;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class MemberLoginService {

    private final MemberRepository memberRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final AuthTokenService authTokenService;
    private final LoginSessionService loginSessionService;
    private final LoginAttemptLimiter loginAttemptLimiter;

    @Transactional
    public AuthTokens login(LoginRequest request, ClientInfo clientInfo) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        String ip = clientInfo.ip();
        Instant now = Instant.now();
        loginAttemptLimiter.checkAllowed(email, ip, now);

        Member member = memberRepository.findLoginAccountByEmail(email).orElse(null);
        if (member == null || !passwordEncoder.matches(request.password(), member.getPasswordHash())) {
            // 없는 이메일도 똑같이 센다 (계정 존재 여부를 드러내지 않음)
            loginAttemptLimiter.recordFailure(email, ip, now);
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }
        loginAttemptLimiter.recordSuccess(email, ip);

        switch (member.getStatus()) {
            case SUSPENDED -> throw new BusinessException(ErrorCode.SUSPENDED_MEMBER);
            case WITHDRAWN -> throw new BusinessException(ErrorCode.WITHDRAWN_MEMBER);
            case ACTIVE -> {}
        }

        LoginSession session = loginSessionService.create(member, clientInfo);
        return authTokenService.issue(member, session);
    }
}
