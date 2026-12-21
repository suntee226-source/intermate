package com.example.interview_backend.domain.member.dto;

import com.example.interview_backend.domain.member.entity.Member;

public record SignupResponse(
        String email,
        String nickname,
        String nicknameTag
) {
    public static SignupResponse from(Member member) {
        return new SignupResponse(member.getEmail(), member.getNickname(), member.getNicknameTag());
    }
}
