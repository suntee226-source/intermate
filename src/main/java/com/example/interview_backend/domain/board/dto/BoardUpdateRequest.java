package com.example.interview_backend.domain.board.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BoardUpdateRequest(
        @NotBlank(message = "제목을 입력해주세요")
        @Size(max=100, message = "제목을 100자 이하로 입력해주세요.")
        String title,

        @NotBlank(message = "내용을 입력해주세요")
        String content
) {
}
