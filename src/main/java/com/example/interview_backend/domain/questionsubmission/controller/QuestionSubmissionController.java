package com.example.interview_backend.domain.questionsubmission.controller;

import com.example.interview_backend.domain.board.dto.PageResponse;
import com.example.interview_backend.domain.questionsubmission.dto.MyQuestionSubmissionResponse;
import com.example.interview_backend.domain.questionsubmission.dto.QuestionSubmissionCreateRequest;
import com.example.interview_backend.domain.questionsubmission.service.QuestionSubmissionService;
import com.example.interview_backend.security.AuthMember;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/question-submissions")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class QuestionSubmissionController {

    private static final int MAX_PAGE_SIZE = 30;

    private final QuestionSubmissionService submissionService;

    @Operation(summary = "면접 질문 건의",
            description = "관리자가 검토해 승인하면 면접 질문으로 반영된다. 제출 직후 상태는 PENDING.")
    @PostMapping
    public ResponseEntity<MyQuestionSubmissionResponse> submit(
            @AuthenticationPrincipal AuthMember me,
            @Valid @RequestBody QuestionSubmissionCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(submissionService.submit(me.memberId(), request));
    }

    @Operation(summary = "내 질문 건의 목록",
            description = "최신순. 반려되면 reviewComment 에 사유가 담긴다. size 는 1~" + MAX_PAGE_SIZE + "로 보정한다.")
    @GetMapping("/me")
    public ResponseEntity<PageResponse<MyQuestionSubmissionResponse>> mySubmissions(
            @AuthenticationPrincipal AuthMember me,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(submissionService.mySubmissions(me.memberId(),
                Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE)));
    }

    @Operation(summary = "질문 건의 취소",
            description = "검토 전(PENDING) 본인 건의만 취소할 수 있다. 이미 처리됐으면 409, 본인 건의가 아니면 404.")
    @DeleteMapping("/{submissionId}")
    public ResponseEntity<Void> cancel(@AuthenticationPrincipal AuthMember me, @PathVariable Long submissionId) {
        submissionService.cancel(me.memberId(), submissionId);
        return ResponseEntity.noContent().build();
    }
}
