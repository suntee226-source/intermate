package com.example.interview_backend.common.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AiTestRequest(
        @NotBlank @Size(max = 1000) String message
) {
}
