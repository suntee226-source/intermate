package com.example.interview_backend.domain.member.dto;

import com.example.interview_backend.domain.member.entity.Member;

public record SocialLoginResult(Member member, boolean newMember) {
}
