package com.example.interview_backend.domain.admin.member.dto;

import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.member.entity.MemberRole;
import com.example.interview_backend.domain.member.entity.MemberStatus;
import com.example.interview_backend.domain.member.entity.Provider;

import java.time.Instant;

public record AdminMemberSummaryResponse(
        Long id,
        String email,
        String nickname,
        String nicknameTag,
        MemberRole role,
        MemberStatus status,
        // null 이면 이메일 가입
        Provider provider,
        Instant createdAt,
        Instant withdrawnAt
) {
    public static AdminMemberSummaryResponse from(Member member) {
        return new AdminMemberSummaryResponse(member.getId(), member.getEmail(), member.getNickname(), member.getNicknameTag(),
                member.getRole(), member.getStatus(), member.getProvider(),
                member.getCreatedAt(), member.getWithdrawnAt());
    }
}
