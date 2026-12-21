package com.example.interview_backend.domain.board.controller;


import com.example.interview_backend.domain.board.dto.BoardCreateRequest;
import com.example.interview_backend.domain.board.dto.BoardListResponse;
import com.example.interview_backend.domain.board.dto.BoardResponse;
import com.example.interview_backend.domain.board.dto.BoardUpdateRequest;
import com.example.interview_backend.domain.board.dto.PageResponse;
import com.example.interview_backend.domain.board.entity.BoardType;
import com.example.interview_backend.domain.board.service.BoardService;
import com.example.interview_backend.security.AuthMember;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/boards")
public class BoardController {
    private final BoardService boardService;

    public BoardController(BoardService boardService) {
        this.boardService = boardService;
    }

    // 게시판 글 등록
    @PostMapping
    public ResponseEntity<BoardResponse> create(
            @AuthenticationPrincipal AuthMember authMember,
            @Valid @RequestBody BoardCreateRequest request){
        BoardResponse response=boardService.create(authMember.memberId(),request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // 게시판 글 개별 조회
    @GetMapping("/{id}")
    public ResponseEntity<BoardResponse> getDetail(@PathVariable Long id){
        BoardResponse response=boardService.getDetail(id);
        return ResponseEntity.ok(response);
    }

    // 게시글 삭제
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthMember authMember){
        boardService.delete(id, authMember.memberId());
        return ResponseEntity.noContent().build();
    }

    // 게시글 수정
    @PutMapping("/{id}")
    public ResponseEntity<BoardResponse> update(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthMember authMember,
            @Valid @RequestBody BoardUpdateRequest request){
        return ResponseEntity.ok(boardService.update(id,authMember.memberId(),request));
    }

    @GetMapping
    public ResponseEntity<PageResponse<BoardListResponse>>  getList(
            @RequestParam BoardType boardType,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
            ){
        return ResponseEntity.ok(boardService.getList(boardType,keyword, page,size));

    }

}
