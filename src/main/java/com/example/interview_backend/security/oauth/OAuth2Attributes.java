package com.example.interview_backend.security.oauth;

import com.example.interview_backend.domain.member.entity.Provider;
import lombok.Getter;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.util.StringUtils;

import java.util.Locale;
import java.util.Map;

@Getter
public class OAuth2Attributes {

    private final Provider provider;
    private final String providerId;
    private final String nickname;          // null 가능
    private final Map<String, Object> attributes;

    private OAuth2Attributes(Provider provider, String providerId, String nickname, Map<String, Object> attributes) {
        if (!StringUtils.hasText(providerId)) {
            // null 로 가입시키면 (provider, null) 은 UNIQUE 로 막히지 않아 로그인마다 회원이 새로 생긴다
            throw oauth2Error("invalid_user_info");
        }
        this.provider = provider;
        this.providerId = providerId;
        this.nickname = StringUtils.hasText(nickname) ? nickname.trim() : null;
        this.attributes = attributes;
    }

    public static OAuth2Attributes of(String registrationId, Map<String, Object> attributes) {
        Provider provider = toProvider(registrationId);
        return switch (provider) {
            case KAKAO -> ofKakao(attributes);
            case NAVER -> ofNaver(attributes);
            case GOOGLE -> ofGoogle(attributes);
        };
    }

    private static OAuth2Attributes ofKakao(Map<String, Object> attributes) {
        Map<String, Object> kakaoAccount = asMap(attributes.get("kakao_account"));
        Map<String, Object> profile = asMap(kakaoAccount.get("profile"));
        return new OAuth2Attributes(Provider.KAKAO,
                asString(attributes.get("id")),          // 카카오 id 는 숫자(Long)로 온다
                asString(profile.get("nickname")),
                attributes);
    }

    private static OAuth2Attributes ofNaver(Map<String, Object> attributes) {
        Map<String, Object> response = asMap(attributes.get("response"));
        return new OAuth2Attributes(Provider.NAVER,
                asString(response.get("id")),
                asString(response.get("nickname")),
                attributes);
    }

    private static OAuth2Attributes ofGoogle(Map<String, Object> attributes) {
        return new OAuth2Attributes(Provider.GOOGLE,
                asString(attributes.get("sub")),
                asString(attributes.get("name")),
                attributes);
    }

    private static Provider toProvider(String registrationId) {
        try {
            return Provider.valueOf(registrationId.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw oauth2Error("unsupported_provider");
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(Object value) {
        return value instanceof Map<?, ?> map ? (Map<String, Object>) map : Map.of();
    }

    private static String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static OAuth2AuthenticationException oauth2Error(String code) {
        return new OAuth2AuthenticationException(new OAuth2Error(code));
    }
}
