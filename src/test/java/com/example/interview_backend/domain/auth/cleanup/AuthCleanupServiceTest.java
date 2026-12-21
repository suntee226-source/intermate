package com.example.interview_backend.domain.auth.cleanup;

import com.example.interview_backend.config.JpaAuditingConfig;
import com.example.interview_backend.domain.auth.entity.EmailVerification;
import com.example.interview_backend.domain.auth.entity.VerificationPurpose;
import com.example.interview_backend.domain.auth.entity.LoginSession;
import com.example.interview_backend.domain.auth.entity.RefreshToken;
import com.example.interview_backend.domain.auth.repository.EmailVerificationRepository;
import com.example.interview_backend.domain.auth.repository.LoginSessionRepository;
import com.example.interview_backend.domain.auth.repository.RefreshTokenRepository;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.support.MySqlTestcontainersConfig;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Import;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "auth.cleanup.enabled=true",
        "auth.cleanup.cron=0 0 4 * * *",
        "auth.cleanup.retention=7d"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({MySqlTestcontainersConfig.class, JpaAuditingConfig.class, AuthCleanupService.class})
@EnableConfigurationProperties(AuthCleanupProperties.class)
class AuthCleanupServiceTest {

    private static final Duration SESSION_VALIDITY = Duration.ofDays(14);

    @Autowired
    AuthCleanupService cleanupService;

    @Autowired
    LoginSessionRepository sessionRepository;

    @Autowired
    RefreshTokenRepository tokenRepository;

    @Autowired
    EmailVerificationRepository emailVerificationRepository;

    @Autowired
    EntityManager em;

    Instant now;
    Member member;

    @BeforeEach
    void setUp() {
        now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        member = Member.createLocal("cleanup@example.com", "hash", "정리테스터", "0001", now);
        em.persist(member);
    }

    @Test
    void 보관_기간이_지난_만료_세션과_그_토큰만_삭제한다() {
        LoginSession active = session(now.minus(1, ChronoUnit.DAYS));
        LoginSession recentlyExpired = session(now.minus(SESSION_VALIDITY).minus(1, ChronoUnit.DAYS));
        LoginSession longExpired = session(now.minus(SESSION_VALIDITY).minus(10, ChronoUnit.DAYS));
        RefreshToken activeToken = token("active", active);
        RefreshToken recentToken = token("recent", recentlyExpired);
        token("old-1", longExpired);
        token("old-2", longExpired);
        flushAndClear();

        AuthCleanupResult result = cleanupService.cleanup(now);

        assertThat(result.refreshTokens()).isEqualTo(2);
        assertThat(result.loginSessions()).isEqualTo(1);
        assertThat(sessionRepository.findAll()).extracting(LoginSession::getId)
                .containsExactlyInAnyOrder(active.getId(), recentlyExpired.getId());
        assertThat(tokenRepository.findAll()).extracting(RefreshToken::getId)
                .containsExactlyInAnyOrder(activeToken.getId(), recentToken.getId());
    }

    @Test
    void 폐기된_지_보관_기간이_지난_세션은_만료되지_않았어도_삭제한다() {
        LoginSession revokedLongAgo = session(now.minus(1, ChronoUnit.DAYS));
        revokedLongAgo.revoke(now.minus(10, ChronoUnit.DAYS));
        LoginSession revokedRecently = session(now.minus(1, ChronoUnit.DAYS));
        revokedRecently.revoke(now.minus(1, ChronoUnit.DAYS));
        token("revoked-long-ago", revokedLongAgo);
        RefreshToken keptToken = token("revoked-recently", revokedRecently);
        flushAndClear();

        AuthCleanupResult result = cleanupService.cleanup(now);

        assertThat(result.loginSessions()).isEqualTo(1);
        assertThat(result.refreshTokens()).isEqualTo(1);
        assertThat(sessionRepository.findAll()).extracting(LoginSession::getId)
                .containsExactly(revokedRecently.getId());
        assertThat(tokenRepository.findAll()).extracting(RefreshToken::getId)
                .containsExactly(keptToken.getId());
    }

    @Test
    void 세션이_살아_있으면_회전으로_폐기된_토큰도_재사용_탐지를_위해_남긴다() {
        LoginSession active = session(now.minus(1, ChronoUnit.DAYS));
        RefreshToken rotated = token("rotated", active);
        rotated.revoke(now.minus(10, ChronoUnit.DAYS));
        RefreshToken current = token("current", active);
        flushAndClear();

        AuthCleanupResult result = cleanupService.cleanup(now);

        assertThat(result.refreshTokens()).isZero();
        assertThat(result.loginSessions()).isZero();
        assertThat(tokenRepository.findAll()).extracting(RefreshToken::getId)
                .containsExactlyInAnyOrder(rotated.getId(), current.getId());
    }

    @Test
    void 보관_기간이_지난_만료_이메일_인증만_삭제한다() {
        EmailVerification old = emailVerificationRepository.save(
                EmailVerification.issue("old@example.com", VerificationPurpose.SIGNUP, "hash", now.minus(10, ChronoUnit.DAYS)));
        EmailVerification recent = emailVerificationRepository.save(
                EmailVerification.issue("recent@example.com", VerificationPurpose.SIGNUP, "hash", now.minus(1, ChronoUnit.DAYS)));
        EmailVerification valid = emailVerificationRepository.save(
                EmailVerification.issue("valid@example.com", VerificationPurpose.SIGNUP, "hash", now.plus(5, ChronoUnit.MINUTES)));
        flushAndClear();

        AuthCleanupResult result = cleanupService.cleanup(now);

        assertThat(result.emailVerifications()).isEqualTo(1);
        assertThat(emailVerificationRepository.findAll()).extracting(EmailVerification::getId)
                .containsExactlyInAnyOrder(recent.getId(), valid.getId())
                .doesNotContain(old.getId());
    }

    @Test
    void 지울_것이_없으면_모두_0을_돌려준다() {
        AuthCleanupResult result = cleanupService.cleanup(now);

        assertThat(result.total()).isZero();
    }

    /** createdAt 시점에 만들어진 세션. 만료 시각은 createdAt + SESSION_VALIDITY */
    private LoginSession session(Instant createdAt) {
        LoginSession session = LoginSession.create(member, "127.0.0.1", "JUnit", SESSION_VALIDITY, createdAt);
        em.persist(session);
        return session;
    }

    private RefreshToken token(String hash, LoginSession session) {
        RefreshToken token = RefreshToken.create(hash, session);
        em.persist(token);
        return token;
    }

    private void flushAndClear() {
        em.flush();
        em.clear();
    }
}
