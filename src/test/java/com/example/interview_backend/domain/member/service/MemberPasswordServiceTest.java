package com.example.interview_backend.domain.member.service;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.common.util.HashUtils;
import com.example.interview_backend.domain.auth.entity.EmailVerification;
import com.example.interview_backend.domain.auth.entity.LoginSession;
import com.example.interview_backend.domain.auth.entity.VerificationPurpose;
import com.example.interview_backend.domain.auth.repository.EmailVerificationRepository;
import com.example.interview_backend.domain.auth.service.AuthTokenService;
import com.example.interview_backend.domain.auth.service.LoginSessionService;
import com.example.interview_backend.domain.member.dto.PasswordChangeRequest;
import com.example.interview_backend.domain.member.dto.PasswordResetRequest;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.member.entity.Provider;
import com.example.interview_backend.domain.member.repository.MemberRepository;
import com.example.interview_backend.security.ClientInfo;
import com.example.interview_backend.security.email.EmailVerificationProperties;
import com.example.interview_backend.security.login.LoginAttemptLimiter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class MemberPasswordServiceTest {

    private static final String EMAIL = "user@intermate.site";
    private static final String CODE = "123456";
    private static final String NEW_PASSWORD = "newPass1!";
    private static final ClientInfo CLIENT = new ClientInfo("203.0.113.10", "test");
    private static final EmailVerificationProperties PROPERTIES = new EmailVerificationProperties(
            Duration.ofMinutes(5), Duration.ofSeconds(60), 5, Duration.ofMinutes(30));

    @Mock MemberRepository memberRepository;
    @Mock EmailVerificationRepository emailVerificationRepository;
    @Mock BCryptPasswordEncoder passwordEncoder;
    @Mock LoginAttemptLimiter loginAttemptLimiter;
    @Mock LoginSessionService loginSessionService;
    @Mock AuthTokenService authTokenService;
    MemberPasswordService service;

    @BeforeEach
    void setUp() {
        service = new MemberPasswordService(memberRepository, emailVerificationRepository, PROPERTIES,
                passwordEncoder, loginAttemptLimiter, loginSessionService, authTokenService);
    }

    // ---- 재설정 ----

    @Test
    void 인증한_코드로_재설정하면_비밀번호가_바뀌고_모든_세션이_끊기고_잠금이_풀린다() {
        EmailVerification verification = verifiedResetVerification();
        Member member = localMember();
        given(emailVerificationRepository.findTopByEmailAndPurposeOrderByIdDesc(EMAIL, VerificationPurpose.PASSWORD_RESET))
                .willReturn(Optional.of(verification));
        given(memberRepository.findLoginAccountByEmail(EMAIL)).willReturn(Optional.of(member));
        given(passwordEncoder.encode(NEW_PASSWORD)).willReturn("new-hash");

        service.reset(new PasswordResetRequest(" User@Intermate.site ", CODE, NEW_PASSWORD));

        assertThat(member.getPasswordHash()).isEqualTo("new-hash");
        assertThat(member.getSecurityVersion()).isEqualTo(1L);
        assertThat(verification.isConsumed()).isTrue();
        verify(loginAttemptLimiter).clearAccount(EMAIL);
    }

    @Test
    void 인증하지_않았으면_재설정할_수_없다() {
        given(emailVerificationRepository.findTopByEmailAndPurposeOrderByIdDesc(EMAIL, VerificationPurpose.PASSWORD_RESET))
                .willReturn(Optional.empty());

        assertError(() -> service.reset(new PasswordResetRequest(EMAIL, CODE, NEW_PASSWORD)),
                ErrorCode.EMAIL_NOT_VERIFIED);
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void 인증된_상태라도_코드가_다르면_재설정할_수_없다() {
        given(emailVerificationRepository.findTopByEmailAndPurposeOrderByIdDesc(EMAIL, VerificationPurpose.PASSWORD_RESET))
                .willReturn(Optional.of(verifiedResetVerification()));

        assertError(() -> service.reset(new PasswordResetRequest(EMAIL, "999999", NEW_PASSWORD)),
                ErrorCode.VERIFICATION_CODE_MISMATCH);
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void 새_비밀번호가_정책에_맞지_않으면_인증을_쓰지_않는다() {
        assertError(() -> service.reset(new PasswordResetRequest(EMAIL, CODE, "short")),
                ErrorCode.INVALID_PASSWORD_FORMAT);
        verify(emailVerificationRepository, never()).findTopByEmailAndPurposeOrderByIdDesc(any(), any());
    }

    // ---- 변경 ----

    @Test
    void 현재_비밀번호가_맞으면_바꾸고_이_기기에_새_세션을_발급한다() {
        Member member = localMember();
        given(memberRepository.findByIdForUpdate(1L)).willReturn(Optional.of(member));
        given(passwordEncoder.matches("oldPass1!", "hash")).willReturn(true);
        given(passwordEncoder.matches(NEW_PASSWORD, "hash")).willReturn(false);
        given(passwordEncoder.encode(NEW_PASSWORD)).willReturn("new-hash");
        LoginSession session = LoginSession.create(member, CLIENT.ip(), CLIENT.userAgent(), Duration.ofDays(14), Instant.now());
        given(loginSessionService.create(member, CLIENT)).willReturn(session);

        service.change(1L, new PasswordChangeRequest("oldPass1!", NEW_PASSWORD), CLIENT);

        assertThat(member.getPasswordHash()).isEqualTo("new-hash");
        assertThat(member.getSecurityVersion()).isEqualTo(1L);
        verify(loginAttemptLimiter).recordSuccess(EMAIL, CLIENT.ip());
        verify(authTokenService).issue(member, session);
    }

    @Test
    void 현재_비밀번호가_틀리면_로그인_실패로_센다() {
        given(memberRepository.findByIdForUpdate(1L)).willReturn(Optional.of(localMember()));
        given(passwordEncoder.matches("wrong", "hash")).willReturn(false);

        assertError(() -> service.change(1L, new PasswordChangeRequest("wrong", NEW_PASSWORD), CLIENT),
                ErrorCode.INVALID_CURRENT_PASSWORD);
        verify(loginAttemptLimiter).recordFailure(eq(EMAIL), eq(CLIENT.ip()), any(Instant.class));
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void 현재와_같은_비밀번호로는_바꿀_수_없다() {
        given(memberRepository.findByIdForUpdate(1L)).willReturn(Optional.of(localMember()));
        given(passwordEncoder.matches(NEW_PASSWORD, "hash")).willReturn(true);

        assertError(() -> service.change(1L, new PasswordChangeRequest(NEW_PASSWORD, NEW_PASSWORD), CLIENT),
                ErrorCode.SAME_AS_CURRENT_PASSWORD);
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void 소셜_계정은_비밀번호를_바꿀_수_없다() {
        given(memberRepository.findByIdForUpdate(1L))
                .willReturn(Optional.of(Member.createSocial(Provider.GOOGLE, "google-1", "회원", "0001")));

        assertError(() -> service.change(1L, new PasswordChangeRequest("any", NEW_PASSWORD), CLIENT),
                ErrorCode.PASSWORD_NOT_SET);
    }

    private static Member localMember() {
        return Member.createLocal(EMAIL, "hash", "회원", "0001", Instant.now());
    }

    private static EmailVerification verifiedResetVerification() {
        Instant now = Instant.now();
        EmailVerification v = EmailVerification.issue(EMAIL, VerificationPurpose.PASSWORD_RESET,
                HashUtils.sha256Hex(CODE), now.plusSeconds(300));
        v.verify(HashUtils.sha256Hex(CODE), now, PROPERTIES.maxAttempts());
        return v;
    }

    private static void assertError(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(expected);
    }
}
