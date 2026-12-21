package com.example.interview_backend.domain.member.service;

import com.example.interview_backend.domain.member.dto.SocialLoginResult;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.member.entity.NicknamePolicy;
import com.example.interview_backend.domain.member.entity.Provider;
import com.example.interview_backend.domain.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class SocialMemberService {

    private static final int MAX_REGISTER_ATTEMPTS = 3;
    private static final String NICKNAME_PREFIX = "user_";
    private static final String NICKNAME_CHARS = "abcdefghijklmnopqrstuvwxyz0123456789";
    private static final int NICKNAME_RANDOM_LENGTH = 8;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final MemberRepository memberRepository;
    private final NicknameTagAllocator nicknameTagAllocator;

    public SocialLoginResult findOrRegister(Provider provider, String providerId, String providerNickname) {
        Optional<Member> existing = memberRepository.findByProviderAndProviderId(provider, providerId);
        if (existing.isPresent()) {
            return new SocialLoginResult(existing.get(), false);
        }

        for (int attempt = 1; attempt <= MAX_REGISTER_ATTEMPTS; attempt++) {
            try {
                String nickname = resolveDefaultNickname(providerNickname);
                Member member = memberRepository.saveAndFlush(Member.createSocial(
                        provider, providerId, nickname, nicknameTagAllocator.allocate(nickname)));
                return new SocialLoginResult(member, true);
            } catch (DataIntegrityViolationException e) {
                Optional<Member> registered = memberRepository.findByProviderAndProviderId(provider, providerId);
                if (registered.isPresent()) {
                    return new SocialLoginResult(registered.get(), false);
                }
                if (attempt == MAX_REGISTER_ATTEMPTS) {
                    throw e;
                }
            }
        }
        throw new IllegalStateException("unreachable");
    }

    /** 제공자 닉네임을 그대로 쓴다. 다른 회원과 겹치면 태그로 구분되므로 접미사를 붙이지 않는다 */
    private String resolveDefaultNickname(String providerNickname) {
        if (providerNickname != null && !providerNickname.isBlank() && NicknamePolicy.isAllowed(providerNickname)) {
            return truncate(providerNickname.strip(), NicknamePolicy.MAX_LENGTH);
        }
        return generateTemporaryNickname();
    }

    private String generateTemporaryNickname() {
        String candidate;
        do {
            candidate = NICKNAME_PREFIX + randomString(NICKNAME_RANDOM_LENGTH);
        } while (!NicknamePolicy.isAllowed(candidate));
        return candidate;
    }

    private static String truncate(String value, int maxLength) {
        if (value.codePointCount(0, value.length()) <= maxLength) {
            return value;
        }
        return value.substring(0, value.offsetByCodePoints(0, maxLength));
    }

    private static String randomString(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(NICKNAME_CHARS.charAt(RANDOM.nextInt(NICKNAME_CHARS.length())));
        }
        return sb.toString();
    }
}
