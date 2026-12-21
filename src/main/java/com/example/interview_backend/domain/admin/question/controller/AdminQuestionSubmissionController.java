package com.example.interview_backend.domain.admin.question.controller;

import com.example.interview_backend.domain.admin.question.dto.AdminQuestionSubmissionResponse;
import com.example.interview_backend.domain.admin.question.dto.QuestionSubmissionApproveRequest;
import com.example.interview_backend.domain.admin.question.dto.QuestionSubmissionRejectRequest;
import com.example.interview_backend.domain.admin.question.dto.SimilarQuestionSearchResponse;
import com.example.interview_backend.domain.admin.question.service.AdminQuestionSubmissionService;
import com.example.interview_backend.domain.board.dto.PageResponse;
import com.example.interview_backend.domain.questionsubmission.entity.QuestionSubmissionStatus;
import com.example.interview_backend.security.AuthMember;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "관리자 - 질문 건의")
@RestController
@RequestMapping("/api/admin/question-submissions")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class AdminQuestionSubmissionController {

    private static final int MAX_PAGE_SIZE = 100;

    private final AdminQuestionSubmissionService adminSubmissionService;

    @Operation(summary = "질문 건의 목록", description = "최신순. status 를 생략하면 전체. size 는 1~" + MAX_PAGE_SIZE + "(기본 20)로 보정한다.")
    @GetMapping
    public ResponseEntity<PageResponse<AdminQuestionSubmissionResponse>> list(
            @RequestParam(required = false) QuestionSubmissionStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminSubmissionService.list(status,
                Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE)));
    }

    @Operation(summary = "질문 건의 상세")
    @GetMapping("/{submissionId}")
    public ResponseEntity<AdminQuestionSubmissionResponse> detail(@PathVariable Long submissionId) {
        return ResponseEntity.ok(adminSubmissionService.detail(submissionId));
    }

    @Operation(summary = "건의와 비슷한 기존 질문",
            description = "건의 문장에서 키워드를 뽑아 LIKE 로 후보를 찾고, 문장 유사도와 키워드 일치율로 정렬한다. "
                    + "메인·꼬리, 활성·비활성 질문을 모두 본다. limit 은 1~50(기본 10).")
    @GetMapping("/{submissionId}/similar-questions")
    public ResponseEntity<SimilarQuestionSearchResponse> similarQuestions(
            @PathVariable Long submissionId,
            @RequestParam(required = false) Integer limit) {
        return ResponseEntity.ok(adminSubmissionService.similarQuestions(submissionId, limit));
    }

    @Operation(summary = "질문 건의 승인",
            description = "요청 내용으로 질문과 채점 기준을 만들어 반영한다. 핵심 포인트 weight 합이 100 이 아니면 400"
                    + "(INVALID_QUESTION_CRITERIA), 이미 처리된 건의면 409(QUESTION_SUBMISSION_ALREADY_REVIEWED).")
    @PostMapping("/{submissionId}/approve")
    public ResponseEntity<AdminQuestionSubmissionResponse> approve(
            @AuthenticationPrincipal AuthMember admin,
            @PathVariable Long submissionId,
            @Valid @RequestBody QuestionSubmissionApproveRequest request) {
        return ResponseEntity.ok(adminSubmissionService.approve(admin.memberId(), submissionId, request));
    }

    @Operation(summary = "질문 건의 반려", description = "이미 처리된 건의면 409(QUESTION_SUBMISSION_ALREADY_REVIEWED).")
    @PostMapping("/{submissionId}/reject")
    public ResponseEntity<AdminQuestionSubmissionResponse> reject(
            @AuthenticationPrincipal AuthMember admin,
            @PathVariable Long submissionId,
            @Valid @RequestBody QuestionSubmissionRejectRequest request) {
        return ResponseEntity.ok(adminSubmissionService.reject(admin.memberId(), submissionId, request));
    }
}
