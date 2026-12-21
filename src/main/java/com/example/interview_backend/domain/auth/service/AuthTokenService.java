package com.example.interview_backend.domain.auth.service;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.common.util.HashUtils;
import com.example.interview_backend.domain.auth.dto.AuthTokens;
import com.example.interview_backend.domain.auth.entity.LoginSession;
import com.example.interview_backend.domain.auth.entity.RefreshToken;
import com.example.interview_backend.domain.auth.repository.LoginSessionRepository;
import com.example.interview_backend.domain.auth.repository.RefreshTokenRepository;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.security.jwt.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthTokenService {

    private static final int REFRESH_TOKEN_BYTES = 32;   // 256bit
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final RefreshTokenRepository refreshTokenRepository;
    private final LoginSessionRepository loginSessionRepository;
    private final JwtTokenProvider jwtTokenProvider;

    @Transactional
    public AuthTokens issue(Member member, LoginSession session) {
        return issueTokens(member, session);
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public AuthTokens reissue(String rawRefreshToken) {
        Instant now = Instant.now();

        RefreshToken token = refreshTokenRepository.findWithSessionByTokenHash(HashUtils.sha256Hex(rawRefreshToken))
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN));
        LoginSession session = token.getSession();

        if (token.isRevoked()) {
            // 정상 사용자는 항상 최신 토큰만 갖고 있으므로, 폐기된 토큰 사용 = 누군가 예전 토큰을 복사해 간 것
            log.warn("Refresh token reuse detected. sessionId={}", session.getId());
            revokeSession(session, now);
            throw new BusinessException(ErrorCode.REFRESH_TOKEN_REUSED);
        }

        if (token.isExpired(now) || !session.isUsable(now)) {
            throw new BusinessException(ErrorCode.SESSION_EXPIRED);
        }

        token.revoke(now);
        return issueTokens(session.getMember(), session);
    }

    @Transactional
    public void logout(String rawRefreshToken, String sessionIdFromAccessToken) {
        Instant now = Instant.now();

        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            refreshTokenRepository.findWithSessionByTokenHash(HashUtils.sha256Hex(rawRefreshToken))
                    .ifPresent(token -> revokeSession(token.getSession(), now));
        }
        if (sessionIdFromAccessToken != null) {
            loginSessionRepository.findById(sessionIdFromAccessToken)
                    .ifPresent(session -> revokeSession(session, now));
        }
    }

    private AuthTokens issueTokens(Member member, LoginSession session) {
        String rawRefreshToken = generateRefreshToken();
        RefreshToken refreshToken = refreshTokenRepository.save(RefreshToken.create(HashUtils.sha256Hex(rawRefreshToken), session));

        String accessToken = jwtTokenProvider.createAccessToken(member.getId(), member.getRole(), session.getId());

        return new AuthTokens(
                accessToken,
                jwtTokenProvider.getAccessTokenValiditySeconds(),
                rawRefreshToken,
                refreshToken.getExpiresAt());
    }

    private void revokeSession(LoginSession session, Instant now) {
        session.revoke(now);
        refreshTokenRepository.revokeAllBySessionId(session.getId(), now);
    }

    /** 추측 불가능한 랜덤 문자열 (JWT 아님). URL·쿠키에 안전한 Base64URL refresh 토큰은 jwt로 만들어도 이득이 없음. db 조회가 불가피하기 때문 */
    public static String generateRefreshToken() {
        byte[] bytes = new byte[REFRESH_TOKEN_BYTES];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
