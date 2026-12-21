package com.example.interview_backend.security.handler;

import com.example.interview_backend.domain.auth.dto.AuthTokens;
import com.example.interview_backend.domain.auth.entity.LoginSession;
import com.example.interview_backend.domain.auth.service.AuthTokenService;

import com.example.interview_backend.domain.auth.service.LoginSessionService;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.member.repository.MemberRepository;
import com.example.interview_backend.security.ClientInfo;
import com.example.interview_backend.security.cookie.RefreshTokenCookieFactory;
import com.example.interview_backend.security.oauth.CustomOAuth2User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class OAuth2SuccessHandler extends SimpleUrlAuthenticationSuccessHandler {
    @Value("${frontend.url}")   // 기본값 없음 — 프로필별 yaml 에 반드시 설정
    private String frontendUrl;

    private final MemberRepository memberRepository;
    private final RefreshTokenCookieFactory refreshTokenCookieFactory;
    private final LoginSessionService loginSessionService;
    private final AuthTokenService authTokenService;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException {
        CustomOAuth2User principal = (CustomOAuth2User) authentication.getPrincipal();

        Member member = memberRepository.findById(principal.getMemberId()).orElse(null);

        if (member == null || !member.isActive()) {
            //프론트 실제 에러 경로로 리다이렉트 추후 변경
            getRedirectStrategy().sendRedirect(request, response, frontendUrl);
            return;
        }
        LoginSession loginSession = loginSessionService.create(member, ClientInfo.from(request));
        AuthTokens authTokens = authTokenService.issue(member, loginSession);

        response.addHeader(HttpHeaders.SET_COOKIE,
                refreshTokenCookieFactory.create(authTokens.refreshToken(), authTokens.refreshTokenExpiresAt()).toString());

        clearAuthenticationAttributes(request);

        getRedirectStrategy().sendRedirect(request, response, frontendUrl);
    }
}
