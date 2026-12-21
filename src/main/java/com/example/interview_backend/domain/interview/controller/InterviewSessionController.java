package com.example.interview_backend.domain.interview.controller;

import com.example.interview_backend.domain.board.dto.PageResponse;
import com.example.interview_backend.domain.interview.dto.MySessionResponse;
import com.example.interview_backend.domain.interview.dto.SessionResponse;
import com.example.interview_backend.domain.interview.dto.SessionStartRequest;
import com.example.interview_backend.domain.interview.entity.SessionStatus;
import com.example.interview_backend.domain.interview.service.InterviewSessionService;
import com.example.interview_backend.security.AuthMember;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/interview-sessions")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class InterviewSessionController {

    private final InterviewSessionService sessionService;

    private static final int MAX_PAGE_SIZE = 30;

    @Operation(summary = "내 면접 목록 조회",
            description = "로그인한 회원의 면접을 시작 시각 최신순으로 조회한다. status(IN_PROGRESS, GRADING, COMPLETED, ABANDONED)를 "
                    + "생략하면 모든 상태를 조회한다. 질문·답변·피드백은 면접 상세 조회로 확인한다. "
                    + "page는 0부터 시작하고, size는 1~" + MAX_PAGE_SIZE + "(기본 10)로 보정한다.")
    @GetMapping
    public ResponseEntity<PageResponse<MySessionResponse>> list(
            @AuthenticationPrincipal AuthMember authMember,
            @RequestParam(required = false) SessionStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        return ResponseEntity.ok(sessionService.list(authMember.memberId(), status, safePage, safeSize));
    }

    @Operation(summary = "면접 시작",
            description = "고른 카테고리(하위 카테고리 포함)와 난이도의 질문을 무작위로 출제한다. "
                    + "진행 중인 면접이 이미 있으면 409(ACTIVE_SESSION_EXISTS), "
                    + "출제할 질문이 부족하면 409(NOT_ENOUGH_QUESTIONS).")
    @PostMapping
    public ResponseEntity<SessionResponse> start(@AuthenticationPrincipal AuthMember authMember,
                                                 @Valid @RequestBody SessionStartRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(sessionService.start(authMember.memberId(), request));
    }

    @Operation(summary = "재면접 시작",
            description = "채점까지 끝난(COMPLETED) 면접과 같은 질문을 같은 순서로 출제해 새 면접을 시작한다. "
                    + "카테고리·난이도는 원래 면접 값을 쓰고, 꼬리 질문은 새 면접에서 채점 결과에 따라 다시 출제된다. "
                    + "그 사이 출제가 중단된 질문은 빼고 시작한다. 원래 면접은 바뀌지 않는다. "
                    + "본인 면접이 아니면 404(SESSION_NOT_FOUND), COMPLETED가 아니면 409(SESSION_NOT_COMPLETED), "
                    + "진행 중인 면접이 이미 있으면 409(ACTIVE_SESSION_EXISTS), "
                    + "다시 출제할 질문이 하나도 없으면 409(NO_RETRY_QUESTIONS).")
    @PostMapping("/{sessionId}/retry")
    public ResponseEntity<SessionResponse> retry(@AuthenticationPrincipal AuthMember authMember,
                                                 @PathVariable Long sessionId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(sessionService.retry(authMember.memberId(), sessionId));
    }

    @Operation(summary = "면접 진행 상황·결과 조회",
            description = "질문·꼬리 질문을 출제 순서대로 반환한다. 진행 중에는 답변 상태만 보여주고, "
                    + "질문별 피드백과 총점은 COMPLETED가 된 뒤에만 반환한다. 질문별 점수는 제공하지 않는다. "
                    + "면접을 끝낸 뒤 GRADING이면 COMPLETED가 될 때까지 이 API로 확인한다.")
    @GetMapping("/{sessionId}")
    public ResponseEntity<SessionResponse> get(@AuthenticationPrincipal AuthMember authMember,
                                               @PathVariable Long sessionId) {
        return ResponseEntity.ok(sessionService.get(authMember.memberId(), sessionId));
    }

    @Operation(summary = "면접 완료",
            description = "면접을 끝낸다. 모든 답변(꼬리 질문 포함)의 채점이 끝났으면 바로 COMPLETED가 되어 "
                    + "질문별 피드백과 총점(0~100)이 함께 담긴다. 꼬리 질문이 나올 수 없는 답변(followUpPossible=false)이 "
                    + "아직 채점 중이면 GRADING이 되고, 남은 채점이 끝나면 서버가 COMPLETED로 바꾼다. "
                    + "답하지 않은 질문, 채점에 실패한 답변, 꼬리 질문이 나올 수 있는데 아직 채점 중인 답변이 있으면 "
                    + "409(GRADING_NOT_FINISHED). GRADING 중 채점에 실패한 답변은 답변 제출 API로 다시 제출한다.")
    @PostMapping("/{sessionId}/completion")
    public ResponseEntity<SessionResponse> complete(@AuthenticationPrincipal AuthMember authMember,
                                                    @PathVariable Long sessionId) {
        return ResponseEntity.ok(sessionService.complete(authMember.memberId(), sessionId));
    }

    @Operation(summary = "면접 중단",
            description = "진행 중인 면접을 중단(ABANDONED)한다. 중단한 면접은 이어서 진행할 수 없고, "
                    + "이미 채점된 답변은 남는다. 진행 중이 아니면 409(SESSION_NOT_IN_PROGRESS).")
    @PostMapping("/{sessionId}/abandonment")
    public ResponseEntity<Void> abandon(@AuthenticationPrincipal AuthMember authMember,
                                        @PathVariable Long sessionId) {
        sessionService.abandon(authMember.memberId(), sessionId);
        return ResponseEntity.noContent().build();
    }
}
