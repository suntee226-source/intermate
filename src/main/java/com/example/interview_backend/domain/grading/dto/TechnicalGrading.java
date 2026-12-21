package com.example.interview_backend.domain.grading.dto;

public record TechnicalGrading(
        TechnicalGradingResult result,
        String promptVersion,
        String model
) {
}
