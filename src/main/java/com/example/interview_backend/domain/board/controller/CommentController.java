package com.example.interview_backend.domain.board.controller;

import com.example.interview_backend.domain.board.dto.CommentRequest;
import com.example.interview_backend.domain.board.dto.CommentResponse;
import com.example.interview_backend.domain.board.service.CommentService;
import com.example.interview_backend.security.AuthMember;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @Operation(summary = "댓글 목록",
            description = "오래된 순. 비로그인도 조회할 수 있고, 로그인했으면 내 댓글에 mine=true 가 붙는다.")
    @GetMapping("/boards/{boardId}/comments")
    public ResponseEntity<List<CommentResponse>> list(
            @PathVariable Long boardId,
            @AuthenticationPrincipal AuthMember me) {
        return ResponseEntity.ok(commentService.list(boardId, me));
    }

    @Operation(summary = "댓글 등록", description = "게시글이 없으면 404.")
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/boards/{boardId}/comments")
    public ResponseEntity<CommentResponse> create(
            @PathVariable Long boardId,
            @AuthenticationPrincipal AuthMember me,
            @Valid @RequestBody CommentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(commentService.create(boardId, me, request));
    }

    @Operation(summary = "댓글 수정", description = "본인 댓글만 수정할 수 있다. 댓글이 없으면 404, 본인 댓글이 아니면 403.")
    @SecurityRequirement(name = "bearerAuth")
    @PutMapping("/comments/{commentId}")
    public ResponseEntity<Void> update(
            @PathVariable Long commentId,
            @AuthenticationPrincipal AuthMember me,
            @Valid @RequestBody CommentRequest request) {
        commentService.update(commentId, me, request);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "댓글 삭제", description = "본인 댓글만 삭제할 수 있다. 댓글이 없으면 404, 본인 댓글이 아니면 403.")
    @SecurityRequirement(name = "bearerAuth")
    @DeleteMapping("/comments/{commentId}")
    public ResponseEntity<Void> delete(
            @PathVariable Long commentId,
            @AuthenticationPrincipal AuthMember me) {
        commentService.delete(commentId, me);
        return ResponseEntity.noContent().build();
    }
}
