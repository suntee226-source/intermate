package com.example.interview_backend.domain.admin.member.dto;

import com.example.interview_backend.domain.interview.entity.SessionStatus;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.member.entity.MemberRole;
import com.example.interview_backend.domain.member.entity.MemberStatus;
import com.example.interview_backend.domain.member.entity.Provider;
import com.example.interview_backend.domain.questionsubmission.entity.QuestionSubmissionStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.Map;

public record AdminMemberDetailResponse(
        Long id,
        String email,
        String nickname,
        String nicknameTag,
        MemberRole role,
        MemberStatus status,
        @Schema(description = "소셜 가입 제공자. null 이면 이메일 가입")
        Provider provider,
        Instant emailVerifiedAt,
        boolean nicknameOnboarded,
        Instant nicknameChangedAt,
        String suspensionReason,
        Instant createdAt,
        Instant withdrawnAt,
        InterviewUsage interviews,
        @Schema(description = "상태별 질문 건의 수. 모든 상태가 0 이상으로 채워진다")
        Map<QuestionSubmissionStatus, Long> questionSubmissions
) {
    public static AdminMemberDetailResponse of(Member member, InterviewUsage interviews,
                                               Map<QuestionSubmissionStatus, Long> questionSubmissions) {
        return new AdminMemberDetailResponse(member.getId(), member.getEmail(), member.getNickname(), member.getNicknameTag(),
                member.getRole(), member.getStatus(), member.getProvider(), member.getEmailVerifiedAt(),
                member.isNicknameOnboarded(), member.getNicknameChangedAt(), member.getSuspensionReason(),
                member.getCreatedAt(), member.getWithdrawnAt(), interviews, questionSubmissions);
    }

    public record InterviewUsage(
            long total,
            @Schema(description = "상태별 면접 수. 모든 상태가 0 이상으로 채워진다")
            Map<SessionStatus, Long> byStatus,
            @Schema(description = "완료(COMPLETED)한 면접의 평균 점수. 없으면 null")
            Double averageScore,
            @Schema(description = "마지막으로 면접을 시작한 시각. 없으면 null")
            Instant lastInterviewAt
    ) {
    }
}
