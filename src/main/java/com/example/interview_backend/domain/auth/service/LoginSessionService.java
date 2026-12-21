package com.example.interview_backend.domain.auth.service;

import com.example.interview_backend.domain.auth.entity.LoginSession;
import com.example.interview_backend.domain.auth.repository.LoginSessionRepository;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.security.AuthMember;
import com.example.interview_backend.security.ClientInfo;
import com.example.interview_backend.security.jwt.JwtProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.Duration;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class LoginSessionService {

    private final LoginSessionRepository loginSessionRepository;
    private final JwtProperties jwtProperties;

    @Transactional
    public LoginSession create(Member member, ClientInfo clientInfo) {
        Duration validity = Duration.ofSeconds(jwtProperties.refreshTokenValiditySeconds());
        LoginSession session = LoginSession.create(
                member, clientInfo.ip(), clientInfo.userAgent(), validity, Instant.now());
        return loginSessionRepository.save(session);
    }

    @Transactional(readOnly = true)
    public Optional<AuthMember> validate(AuthMember tokenMember) {
        return loginSessionRepository.findWithMemberById(tokenMember.sessionId())
                .filter(session -> session.getMember().getId().equals(tokenMember.memberId()))
                .filter(session -> session.isUsable(Instant.now()))
                .map(session -> new AuthMember(
                        tokenMember.memberId(), session.getMember().getRole(), session.getId()));
    }
}
