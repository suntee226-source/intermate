package com.example.interview_backend.domain.admin.member.service;

import com.example.interview_backend.domain.admin.member.dto.AdminMemberDetailResponse.InterviewUsage;
import com.example.interview_backend.domain.interview.entity.SessionStatus;
import com.example.interview_backend.domain.interview.repository.InterviewSessionRepository.StatusStat;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

class AdminMemberServiceUsageTest {

    @Test
    void 상태별_수를_0으로_채우고_평균은_완료된_면접만_본다() {
        Instant earlier = Instant.parse("2026-12-01T00:00:00Z");
        Instant later = Instant.parse("2026-12-10T00:00:00Z");

        InterviewUsage usage = AdminMemberService.interviewUsage(List.of(
                stat(SessionStatus.COMPLETED, 3, 72.345, earlier),
                stat(SessionStatus.ABANDONED, 1, null, later)));

        assertThat(usage.total()).isEqualTo(4);
        assertThat(usage.byStatus()).containsOnly(
                entry(SessionStatus.IN_PROGRESS, 0L),
                entry(SessionStatus.GRADING, 0L),
                entry(SessionStatus.COMPLETED, 3L),
                entry(SessionStatus.ABANDONED, 1L));
        assertThat(usage.averageScore()).isEqualTo(72.3);
        assertThat(usage.lastInterviewAt()).isEqualTo(later);
    }

    @Test
    void 면접이_없으면_평균과_마지막_시각은_null() {
        InterviewUsage usage = AdminMemberService.interviewUsage(List.of());

        assertThat(usage.total()).isZero();
        assertThat(usage.averageScore()).isNull();
        assertThat(usage.lastInterviewAt()).isNull();
    }

    private static StatusStat stat(SessionStatus status, long count, Double average, Instant last) {
        return new StatusStat() {
            public SessionStatus getStatus() { return status; }
            public long getCount() { return count; }
            public Double getAverageScore() { return average; }
            public Instant getLastCreatedAt() { return last; }
        };
    }
}
