package com.example.interview_backend.domain.admin.member.controller;

import com.example.interview_backend.domain.admin.member.dto.AdminMemberDetailResponse;
import com.example.interview_backend.domain.admin.member.dto.AdminMemberSummaryResponse;
import com.example.interview_backend.domain.admin.member.service.AdminMemberService;
import com.example.interview_backend.domain.board.dto.PageResponse;
import com.example.interview_backend.domain.member.entity.MemberRole;
import com.example.interview_backend.domain.member.entity.MemberStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "관리자 - 회원")
@RestController
@RequestMapping("/api/admin/members")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class AdminMemberController {

    private static final int MAX_PAGE_SIZE = 100;

    private final AdminMemberService adminMemberService;

    @Operation(summary = "회원 목록",
            description = "최근 가입순. keyword 는 이메일·닉네임 부분 일치, status·role 은 생략하면 전체. "
                    + "size 는 1~" + MAX_PAGE_SIZE + "(기본 20)로 보정한다. ADMIN 만 호출할 수 있다.")
    @GetMapping
    public ResponseEntity<PageResponse<AdminMemberSummaryResponse>> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) MemberStatus status,
            @RequestParam(required = false) MemberRole role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminMemberService.search(keyword, status, role,
                Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE)));
    }

    @Operation(summary = "회원 상세", description = "가입 정보와 면접 이용 현황, 질문 건의 수. ADMIN 만 호출할 수 있다.")
    @GetMapping("/{memberId}")
    public ResponseEntity<AdminMemberDetailResponse> detail(@PathVariable Long memberId) {
        return ResponseEntity.ok(adminMemberService.detail(memberId));
    }
}
