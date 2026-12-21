package com.example.interview_backend.domain.member.dto;

import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.member.entity.MemberRole;

/** hasPassword: 이메일 가입 회원이면 true. 소셜 회원은 비밀번호를 바꿀 수 없어 프론트가 변경 메뉴를 숨긴다 (#97) */
public record MemberResponse(
        Long id,
        String email,
        String nickname,
        String nicknameTag,
        MemberRole role,
        boolean hasPassword
) {
    public static MemberResponse from(Member member) {
        return new MemberResponse(member.getId(), member.getEmail(), member.getNickname(), member.getNicknameTag(),
                member.getRole(), member.getPasswordHash() != null);
    }
}
