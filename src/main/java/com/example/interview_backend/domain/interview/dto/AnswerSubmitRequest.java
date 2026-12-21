package com.example.interview_backend.domain.interview.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AnswerSubmitRequest(
        @NotBlank
        @Size(max = 5000)
        String answerText
) {
}
