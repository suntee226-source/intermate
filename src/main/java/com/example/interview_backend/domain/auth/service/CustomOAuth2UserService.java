package com.example.interview_backend.domain.auth.service;

import com.example.interview_backend.domain.member.dto.SocialLoginResult;
import com.example.interview_backend.domain.member.service.SocialMemberService;
import com.example.interview_backend.security.oauth.CustomOAuth2User;
import com.example.interview_backend.security.oauth.OAuth2Attributes;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;

import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomOAuth2UserService extends DefaultOAuth2UserService {
    private final SocialMemberService socialMemberService;

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oAuth2User = super.loadUser(userRequest);
        String registrationId = userRequest.getClientRegistration().getRegistrationId();

        OAuth2Attributes oAuth2Attributes = OAuth2Attributes.of(registrationId, oAuth2User.getAttributes());
        SocialLoginResult result = socialMemberService.findOrRegister(
                oAuth2Attributes.getProvider(), oAuth2Attributes.getProviderId(), oAuth2Attributes.getNickname());

        return CustomOAuth2User.builder()
                .memberId(result.member().getId())
                .role(result.member().getRole())
                .newMember(result.newMember())
                .attributes(oAuth2Attributes.getAttributes())
                .build();

    }


}
