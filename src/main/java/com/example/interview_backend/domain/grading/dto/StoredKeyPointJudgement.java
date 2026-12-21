package com.example.interview_backend.domain.grading.dto;

import com.example.interview_backend.domain.grading.Coverage;

public record StoredKeyPointJudgement(
        String code,
        Coverage coverage,
        String evidence
) {
}
