package com.example.interview_backend.domain.interview.controller;

import com.example.interview_backend.domain.interview.dto.AnswerGradingResponse;
import com.example.interview_backend.domain.interview.dto.AnswerSubmitRequest;
import com.example.interview_backend.domain.interview.service.InterviewAnswerService;
import com.example.interview_backend.security.AuthMember;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/answers")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class InterviewAnswerController {

    private final InterviewAnswerService answerService;

    @Operation(summary = "답변 제출",
            description = "답변을 제출하면 바로 202로 응답하고 채점은 백그라운드에서 진행된다. "
                    + "followUpPossible이 false면 채점을 기다리지 않고 바로 다음 질문으로 넘어간다. "
                    + "true면 꼬리 질문이 나올 수 있으므로 채점 상태 조회 API로 status가 GRADING이 아닐 때까지 확인한다. "
                    + "FAILED인 답변은 다시 제출할 수 있다(면접을 끝내고 GRADING인 면접에서도 가능).")
    @PostMapping("/{answerId}/submission")
    public ResponseEntity<AnswerGradingResponse> submit(@AuthenticationPrincipal AuthMember authMember,
                                                        @PathVariable Long answerId,
                                                        @Valid @RequestBody AnswerSubmitRequest request) {
        return ResponseEntity.accepted()
                .body(answerService.submit(authMember.memberId(), answerId, request.answerText()));
    }

    @Operation(summary = "채점 상태 조회",
            description = "COMPLETED가 되면 followUp으로 꼬리 질문 여부를 알려준다. followUp이 있으면 꼬리 질문을, 없으면 다음 질문을 진행한다. "
                    + "피드백은 면접을 완료한 뒤 면접 조회 API에서 확인한다.")
    @GetMapping("/{answerId}")
    public ResponseEntity<AnswerGradingResponse> getGrading(@AuthenticationPrincipal AuthMember authMember,
                                                            @PathVariable Long answerId) {
        return ResponseEntity.ok(answerService.getGrading(authMember.memberId(), answerId));
    }
}
