package com.example.interview_backend.domain.member.service;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.domain.member.entity.NicknameTag;
import com.example.interview_backend.domain.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 닉네임에 붙일 태그를 고른다. 같은 닉네임 안에서 아직 쓰이지 않은 태그를 무작위로 준다.
 * 동시에 같은 태그를 고르는 경쟁은 uk_members_nickname_tag 제약이 막는다
 */
@Component
@RequiredArgsConstructor
public class NicknameTagAllocator {

    private static final int MAX_RANDOM_ATTEMPTS = 5;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final MemberRepository memberRepository;

    public String allocate(String nickname) {
        // 대부분의 닉네임은 사용자가 적어 무작위 몇 번이면 빈 태그를 찾는다
        for (int i = 0; i < MAX_RANDOM_ATTEMPTS; i++) {
            String candidate = NicknameTag.random(RANDOM);
            if (!memberRepository.existsByNicknameAndNicknameTag(nickname, candidate)) {
                return candidate;
            }
        }

        // 많이 쓰이는 닉네임이면 사용 중인 태그를 모아 빈 자리에서 고른다
        Set<String> used = new HashSet<>(memberRepository.findNicknameTagsByNickname(nickname));
        if (used.size() >= NicknameTag.CAPACITY) {
            throw new BusinessException(ErrorCode.NICKNAME_TAG_EXHAUSTED);
        }
        List<String> free = new ArrayList<>(NicknameTag.CAPACITY - used.size());
        for (int value = 0; value < NicknameTag.CAPACITY; value++) {
            String tag = NicknameTag.format(value);
            if (!used.contains(tag)) {
                free.add(tag);
            }
        }
        if (free.isEmpty()) {
            throw new BusinessException(ErrorCode.NICKNAME_TAG_EXHAUSTED);
        }
        return free.get(RANDOM.nextInt(free.size()));
    }
}
