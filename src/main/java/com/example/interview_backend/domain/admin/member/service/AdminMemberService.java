package com.example.interview_backend.domain.admin.member.service;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.common.util.LikePatterns;
import com.example.interview_backend.domain.admin.member.dto.AdminMemberDetailResponse;
import com.example.interview_backend.domain.admin.member.dto.AdminMemberDetailResponse.InterviewUsage;
import com.example.interview_backend.domain.admin.member.dto.AdminMemberSummaryResponse;
import com.example.interview_backend.domain.board.dto.PageResponse;
import com.example.interview_backend.domain.interview.entity.SessionStatus;
import com.example.interview_backend.domain.interview.repository.InterviewSessionRepository;
import com.example.interview_backend.domain.interview.repository.InterviewSessionRepository.StatusStat;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.member.entity.MemberRole;
import com.example.interview_backend.domain.member.entity.MemberStatus;
import com.example.interview_backend.domain.member.repository.MemberRepository;
import com.example.interview_backend.domain.questionsubmission.entity.QuestionSubmissionStatus;
import com.example.interview_backend.domain.questionsubmission.repository.QuestionSubmissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** 관리자 회원 조회 (#79). 조회만 하고 회원 상태는 바꾸지 않는다 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminMemberService {

    private final MemberRepository memberRepository;
    private final InterviewSessionRepository interviewSessionRepository;
    private final QuestionSubmissionRepository submissionRepository;

    public PageResponse<AdminMemberSummaryResponse> search(String keyword, MemberStatus status, MemberRole role,
                                                           int page, int size) {
        return PageResponse.from(memberRepository
                .searchForAdmin(LikePatterns.contains(keyword), status, role, PageRequest.of(page, size))
                .map(AdminMemberSummaryResponse::from));
    }

    public AdminMemberDetailResponse detail(Long memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
        InterviewUsage interviews = interviewUsage(interviewSessionRepository.statsByStatusForMember(memberId));

        Map<QuestionSubmissionStatus, Long> submissions = zeroFilled(QuestionSubmissionStatus.class);
        submissionRepository.countByStatusForMember(memberId)
                .forEach(c -> submissions.put(c.getStatus(), c.getCount()));

        return AdminMemberDetailResponse.of(member, interviews, submissions);
    }

    static InterviewUsage interviewUsage(List<StatusStat> stats) {
        Map<SessionStatus, Long> byStatus = zeroFilled(SessionStatus.class);
        stats.forEach(s -> byStatus.put(s.getStatus(), s.getCount()));
        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();

        // 평균 점수는 채점까지 끝난 면접만 본다
        Double averageScore = stats.stream()
                .filter(s -> s.getStatus() == SessionStatus.COMPLETED)
                .map(StatusStat::getAverageScore)
                .filter(Objects::nonNull)
                .map(avg -> Math.round(avg * 10) / 10.0)
                .findFirst()
                .orElse(null);
        Instant lastInterviewAt = stats.stream()
                .map(StatusStat::getLastCreatedAt)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .orElse(null);
        return new InterviewUsage(total, byStatus, averageScore, lastInterviewAt);
    }

    private static <E extends Enum<E>> Map<E, Long> zeroFilled(Class<E> type) {
        Map<E, Long> map = new EnumMap<>(type);
        for (E value : type.getEnumConstants()) {
            map.put(value, 0L);
        }
        return map;
    }
}
