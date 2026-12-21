package com.example.interview_backend.domain.auth.cleanup;

import com.example.interview_backend.domain.auth.repository.EmailVerificationRepository;
import com.example.interview_backend.domain.auth.repository.LoginSessionRepository;
import com.example.interview_backend.domain.auth.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AuthCleanupService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final LoginSessionRepository loginSessionRepository;
    private final EmailVerificationRepository emailVerificationRepository;
    private final AuthCleanupProperties properties;

    /**
     * 만료·폐기된 지 보관 기간이 지난 인증 데이터를 삭제한다.
     * refresh_tokens 가 login_sessions 를 FK 로 참조하므로 토큰을 먼저 지운다.
     */
    @Transactional
    public AuthCleanupResult cleanup(Instant now) {
        Instant threshold = now.minus(properties.retention());

        int refreshTokens = refreshTokenRepository.deleteStale(threshold);
        int loginSessions = loginSessionRepository.deleteStale(threshold);
        int emailVerifications = emailVerificationRepository.deleteAllExpiredBefore(threshold);

        return new AuthCleanupResult(refreshTokens, loginSessions, emailVerifications);
    }
}
