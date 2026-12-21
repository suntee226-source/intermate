package com.example.interview_backend.domain.admin.question.dto;

import com.example.interview_backend.domain.question.QuestionDifficulty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 건의를 승인하며 만들 질문. 건의 내용을 그대로 쓰더라도 화면에서 채워 보낸다.
 * 채점 기준 코드는 목록 순서대로 KP1.., MC1.. 로 붙는다.
 */
public record QuestionSubmissionApproveRequest(
        @NotNull
        Long categoryId,
        @NotNull
        QuestionDifficulty difficulty,
        @Schema(description = "반영할 질문 문장 (관리자가 다듬은 것)")
        @NotBlank
        @Size(max = 1000)
        String content,
        @Schema(description = "모범 답안. 채점 프롬프트에 들어간다")
        @Size(max = 3000)
        String modelAnswer,
        @Schema(description = "핵심 포인트. weight 합이 만점(100)이어야 한다")
        @NotEmpty
        @Size(max = 9)
        List<@Valid @NotNull KeyPoint> keyPoints,
        @Schema(description = "오개념(감점). 없으면 빈 목록")
        @Size(max = 9)
        List<@Valid @NotNull Misconception> misconceptions,
        @Schema(description = "true 면 바로 출제한다. false 면 비활성으로 저장해 나중에 켠다")
        boolean activate,
        @Schema(description = "제출자에게 보일 메모 (선택)")
        @Size(max = 500)
        String reviewComment
) {
    public List<Misconception> misconceptionsOrEmpty() {
        return misconceptions == null ? List.of() : misconceptions;
    }

    public record KeyPoint(
            @NotBlank @Size(max = 1000) String content,
            @Positive int weight
    ) {
    }

    public record Misconception(
            @NotBlank @Size(max = 1000) String content,
            @Positive int penalty
    ) {
    }
}
