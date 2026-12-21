package com.example.interview_backend.security;

import com.example.interview_backend.domain.member.entity.MemberRole;

public record AuthMember(Long memberId, MemberRole role, String sessionId) {
}
