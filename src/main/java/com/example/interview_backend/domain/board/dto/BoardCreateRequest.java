package com.example.interview_backend.domain.board.dto;

import com.example.interview_backend.domain.board.entity.BoardType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BoardCreateRequest(

        @NotNull(message = "게시판 종류를 선택해주세요") BoardType boardType,


        @NotBlank(message = "제목을 입력해주세요")
        @Size(max=100, message = "제목은 100자 이하로 입력해주세요") String title,

        @NotBlank(message = "내용을 입력해주세요")
        String content

) {

}
