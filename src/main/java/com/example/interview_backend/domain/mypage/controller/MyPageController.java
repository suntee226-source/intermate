package com.example.interview_backend.domain.mypage.controller;

import com.example.interview_backend.domain.mypage.dto.CategoryStatResponse;
import com.example.interview_backend.domain.mypage.dto.MySummaryResponse;
import com.example.interview_backend.domain.mypage.dto.WeakQuestionResponse;
import com.example.interview_backend.domain.mypage.dto.InterviewCompareResponse;
import com.example.interview_backend.domain.mypage.service.InterviewCompareService;
import com.example.interview_backend.domain.mypage.service.MyPageService;
import io.swagger.v3.oas.annotations.Operation;
import com.example.interview_backend.security.AuthMember;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import com.example.interview_backend.domain.mypage.dto.InterviewRecordResponse;
import com.example.interview_backend.domain.mypage.dto.InterviewDetailResponse;
import org.springframework.web.bind.annotation.PathVariable;
import java.util.List;

@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
public class MyPageController {

    private final MyPageService myPageService;
    private final InterviewCompareService interviewCompareService;

    @GetMapping("/summary")
    public ResponseEntity<MySummaryResponse> summary(@AuthenticationPrincipal AuthMember me) {
        return ResponseEntity.ok(myPageService.summary(me.memberId()));
    }

    @GetMapping("/stats/categories")
    public ResponseEntity<List<CategoryStatResponse>> categoryStats(@AuthenticationPrincipal AuthMember me) {
        return ResponseEntity.ok(myPageService.categoryStats(me.memberId()));
    }

    @GetMapping("/weak-questions")
    public ResponseEntity<List<WeakQuestionResponse>> weakQuestions(
            @AuthenticationPrincipal AuthMember me,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(myPageService.weakQuestions(me.memberId(), categoryId, page, size));
    }

    // 면접 기록 목록
    @GetMapping("/interviews")
    public ResponseEntity<List<InterviewRecordResponse>> interviewRecords(
            @AuthenticationPrincipal AuthMember me,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(
                myPageService.interviewRecords(me.memberId(), page, size)
        );
    }

    // 면접 기록 상세 조회
    @GetMapping("/interviews/{interviewId}")
    public ResponseEntity<InterviewDetailResponse> interviewDetail(
            @AuthenticationPrincipal AuthMember me,
            @PathVariable Long interviewId
    ) {
        return ResponseEntity.ok(
                myPageService.interviewDetail(me.memberId(), interviewId)
        );
    }

    @Operation(summary = "기록 비교 후보 조회",
            description = "기준 면접과 같은 카테고리의 완료된 내 면접을 최신순으로 반환한다. 기준 면접은 빠진다. "
                    + "기준 면접이 본인 것이 아니거나 COMPLETED가 아니면 404(SESSION_NOT_FOUND).")
    @GetMapping("/interviews/{interviewId}/comparables")
    public ResponseEntity<List<InterviewRecordResponse>> comparableInterviews(
            @AuthenticationPrincipal AuthMember me,
            @PathVariable Long interviewId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(
                interviewCompareService.comparables(me.memberId(), interviewId, page, size)
        );
    }

    @Operation(summary = "면접 기록 비교",
            description = "같은 카테고리의 완료된 내 면접 두 개를 질문 단위로 맞춰 비교한다. 점수 차이는 target - base. "
                    + "메인 질문은 base 출제 순서, 그다음 target에만 있는 질문 순이며 꼬리 질문은 메인 질문 바로 뒤에 온다. "
                    + "한쪽에만 있는 질문은 다른 쪽 답변이 null이다. "
                    + "두 id가 같으면 400(INVALID_INPUT), 카테고리가 다르면 400(COMPARE_CATEGORY_MISMATCH), "
                    + "본인 면접이 아니거나 COMPLETED가 아니면 404(SESSION_NOT_FOUND).")
    @GetMapping("/interviews/compare")
    public ResponseEntity<InterviewCompareResponse> compareInterviews(
            @AuthenticationPrincipal AuthMember me,
            @RequestParam Long baseId,
            @RequestParam Long targetId
    ) {
        return ResponseEntity.ok(
                interviewCompareService.compare(me.memberId(), baseId, targetId)
        );
    }
}
