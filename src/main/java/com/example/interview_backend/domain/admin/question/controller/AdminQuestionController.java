package com.example.interview_backend.domain.admin.question.controller;

import com.example.interview_backend.domain.admin.question.dto.SimilarQuestionSearchRequest;
import com.example.interview_backend.domain.admin.question.dto.SimilarQuestionSearchResponse;
import com.example.interview_backend.domain.admin.question.service.SimilarQuestionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "관리자 - 질문")
@RestController
@RequestMapping("/api/admin/questions")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class AdminQuestionController {

    private final SimilarQuestionService similarQuestionService;

    // 한글 문장을 쿼리 스트링에 넣으면 길이 제한에 걸릴 수 있어 본문으로 받는다
    @Operation(summary = "문장으로 유사 질문 검색",
            description = "승인 전에 건의 문장을 고쳤을 때 등, 임의의 문장과 비슷한 기존 질문을 찾는다. 조회만 한다.")
    @PostMapping("/similar-search")
    public ResponseEntity<SimilarQuestionSearchResponse> similarSearch(
            @Valid @RequestBody SimilarQuestionSearchRequest request) {
        return ResponseEntity.ok(similarQuestionService.search(request.content(), request.limit()));
    }
}
