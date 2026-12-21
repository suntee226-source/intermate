package com.example.interview_backend.domain.member.service;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.domain.auth.service.AuthTokenService;
import com.example.interview_backend.domain.auth.service.LoginSessionService;
import com.example.interview_backend.domain.member.dto.LoginRequest;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.member.repository.MemberRepository;
import com.example.interview_backend.security.ClientInfo;
import com.example.interview_backend.security.login.LoginAttemptLimiter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class MemberLoginServiceTest {

    private static final String EMAIL = "user@intermate.site";
    private static final ClientInfo CLIENT = new ClientInfo("203.0.113.10", "test");

    @Mock MemberRepository memberRepository;
    @Mock BCryptPasswordEncoder passwordEncoder;
    @Mock AuthTokenService authTokenService;
    @Mock LoginSessionService loginSessionService;
    @Mock LoginAttemptLimiter loginAttemptLimiter;
    @InjectMocks MemberLoginService service;

    @Test
    void 잠겨_있으면_비밀번호를_확인하지_않고_막는다() {
        willThrow(new BusinessException(ErrorCode.LOGIN_TOO_MANY_ATTEMPTS))
                .given(loginAttemptLimiter).checkAllowed(eq(EMAIL), eq(CLIENT.ip()), any(Instant.class));

        assertThatThrownBy(() -> service.login(new LoginRequest(" User@Intermate.site ", "pw"), CLIENT))
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.LOGIN_TOO_MANY_ATTEMPTS);
        verifyNoInteractions(memberRepository, passwordEncoder);
    }

    @Test
    void 없는_이메일도_실패로_센다() {
        given(memberRepository.findLoginAccountByEmail(EMAIL)).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new LoginRequest(EMAIL, "pw"), CLIENT))
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_CREDENTIALS);
        verify(loginAttemptLimiter).recordFailure(eq(EMAIL), eq(CLIENT.ip()), any(Instant.class));
    }

    @Test
    void 비밀번호가_틀리면_실패로_센다() {
        given(memberRepository.findLoginAccountByEmail(EMAIL))
                .willReturn(Optional.of(Member.createLocal(EMAIL, "hash", "회원", "0001", Instant.now())));
        given(passwordEncoder.matches("wrong", "hash")).willReturn(false);

        assertThatThrownBy(() -> service.login(new LoginRequest(EMAIL, "wrong"), CLIENT))
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_CREDENTIALS);
        verify(loginAttemptLimiter).recordFailure(eq(EMAIL), eq(CLIENT.ip()), any(Instant.class));
        verify(loginAttemptLimiter, never()).recordSuccess(any(), any());
    }

    @Test
    void 비밀번호가_맞으면_실패_기록을_지운다() {
        given(memberRepository.findLoginAccountByEmail(EMAIL))
                .willReturn(Optional.of(Member.createLocal(EMAIL, "hash", "회원", "0001", Instant.now())));
        given(passwordEncoder.matches("right", "hash")).willReturn(true);

        service.login(new LoginRequest(EMAIL, "right"), CLIENT);

        verify(loginAttemptLimiter).recordSuccess(EMAIL, CLIENT.ip());
        verify(loginAttemptLimiter, never()).recordFailure(any(), any(), any());
    }
}
