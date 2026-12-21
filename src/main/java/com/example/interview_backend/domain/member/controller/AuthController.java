package com.example.interview_backend.domain.member.controller;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.domain.auth.dto.AuthTokens;
import com.example.interview_backend.domain.auth.service.AuthTokenService;
import com.example.interview_backend.domain.auth.service.EmailVerificationService;
import com.example.interview_backend.domain.member.dto.EmailSendRequest;
import com.example.interview_backend.domain.member.dto.EmailVerifyRequest;
import com.example.interview_backend.domain.member.dto.LoginRequest;
import com.example.interview_backend.domain.member.dto.LoginResponse;
import com.example.interview_backend.domain.member.dto.PasswordResetRequest;
import com.example.interview_backend.domain.member.dto.SignupRequest;
import com.example.interview_backend.domain.member.dto.SignupResponse;
import com.example.interview_backend.domain.member.service.MemberLoginService;
import com.example.interview_backend.domain.member.service.MemberPasswordService;
import com.example.interview_backend.domain.member.service.MemberSignupService;
import com.example.interview_backend.security.AuthMember;
import com.example.interview_backend.security.ClientInfo;
import com.example.interview_backend.security.cookie.RefreshTokenCookieFactory;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final MemberSignupService memberSignupService;
    private final MemberLoginService memberLoginService;
    private final AuthTokenService authTokenService;
    private final RefreshTokenCookieFactory refreshTokenCookieFactory;
    private final EmailVerificationService emailVerificationService;
    private final MemberPasswordService memberPasswordService;

    @PostMapping("/email/send")
    public ResponseEntity<Void> sendEmailVerification(@Valid @RequestBody EmailSendRequest request) {
        emailVerificationService.send(request.email());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/email/verify")
    public ResponseEntity<Void> verifyEmail(@Valid @RequestBody EmailVerifyRequest request) {
        emailVerificationService.verify(request.email(), request.code());
        return ResponseEntity.noContent().build();
    }

    /** 비밀번호 재설정 코드 발송 (#97). 가입 여부와 관계없이 204 */
    @PostMapping("/password-reset/send")
    public ResponseEntity<Void> sendPasswordReset(@Valid @RequestBody EmailSendRequest request) {
        emailVerificationService.sendPasswordReset(request.email());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/password-reset/verify")
    public ResponseEntity<Void> verifyPasswordReset(@Valid @RequestBody EmailVerifyRequest request) {
        emailVerificationService.verifyPasswordReset(request.email(), request.code());
        return ResponseEntity.noContent().build();
    }

    /** 인증한 코드와 새 비밀번호로 재설정한다. 모든 기기에서 로그아웃되므로 다시 로그인해야 한다 */
    @PostMapping("/password-reset")
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody PasswordResetRequest request) {
        memberPasswordService.reset(request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/signup")
    public ResponseEntity<SignupResponse> signup(@Valid @RequestBody SignupRequest request) {
        SignupResponse signupResponse = memberSignupService.signupMember(request);
        return ResponseEntity.ok(signupResponse);
    }

    /** Access Token 은 바디, Refresh Token 은 HttpOnly 쿠키로 내려준다 */
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request,
                                               HttpServletRequest httpRequest) {
        AuthTokens tokens = memberLoginService.login(request, ClientInfo.from(httpRequest));
        return withTokens(tokens);
    }

    @PostMapping("/reissue")
    public ResponseEntity<LoginResponse> reissue(
            @CookieValue(name = RefreshTokenCookieFactory.COOKIE_NAME, required = false) String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }
        AuthTokens tokens = authTokenService.reissue(refreshToken);
        return withTokens(tokens);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = RefreshTokenCookieFactory.COOKIE_NAME, required = false) String refreshToken,
            @AuthenticationPrincipal AuthMember authMember) {
        authTokenService.logout(refreshToken, authMember != null ? authMember.sessionId() : null);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, refreshTokenCookieFactory.delete().toString())
                .build();
    }

    private ResponseEntity<LoginResponse> withTokens(AuthTokens tokens) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE,
                        refreshTokenCookieFactory.create(tokens.refreshToken(), tokens.refreshTokenExpiresAt()).toString())
                .body(LoginResponse.bearer(tokens.accessToken(), tokens.accessTokenExpiresIn()));
    }
}
