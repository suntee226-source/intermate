package com.example.interview_backend.domain.member.controller;

import com.example.interview_backend.domain.auth.dto.AuthTokens;
import com.example.interview_backend.domain.member.dto.LoginResponse;
import com.example.interview_backend.domain.member.dto.MemberResponse;
import com.example.interview_backend.domain.member.dto.PasswordChangeRequest;
import com.example.interview_backend.domain.member.service.MemberPasswordService;
import com.example.interview_backend.domain.member.service.MemberService;
import com.example.interview_backend.security.AuthMember;
import com.example.interview_backend.security.ClientInfo;
import com.example.interview_backend.security.cookie.RefreshTokenCookieFactory;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/members")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class MemberController {

    private final MemberService memberService;
    private final MemberPasswordService memberPasswordService;
    private final RefreshTokenCookieFactory refreshTokenCookieFactory;

    @GetMapping("/me")
    public ResponseEntity<MemberResponse> me(@AuthenticationPrincipal AuthMember authMember) {
        return ResponseEntity.ok(memberService.getMyInfo(authMember.memberId()));
    }

    /**
     * 비밀번호 변경 (#97). 다른 기기는 로그아웃되고, 이 기기는 새 토큰으로 로그인을 유지한다.
     * 응답은 로그인과 같다: Access Token 은 바디, Refresh Token 은 HttpOnly 쿠키
     */
    @PatchMapping("/me/password")
    public ResponseEntity<LoginResponse> changePassword(@AuthenticationPrincipal AuthMember authMember,
                                                        @Valid @RequestBody PasswordChangeRequest request,
                                                        HttpServletRequest httpRequest) {
        AuthTokens tokens = memberPasswordService.change(
                authMember.memberId(), request, ClientInfo.from(httpRequest));
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE,
                        refreshTokenCookieFactory.create(tokens.refreshToken(), tokens.refreshTokenExpiresAt()).toString())
                .body(LoginResponse.bearer(tokens.accessToken(), tokens.accessTokenExpiresIn()));
    }
}
