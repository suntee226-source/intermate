package com.example.interview_backend.domain.grading.eval;

import com.example.interview_backend.domain.grading.dto.TechnicalGradingResult;

/**
 * 케이스 하나를 한 번 채점한 결과. 채점에 실패하면 result·score는 null이고 error에 이유가 담긴다.
 */
public record EvalRun(
        String questionId,
        String caseId,
        String kind,
        int repeat,
        String answer,
        EvalDataset.Expected expected,
        int expectedScore,
        TechnicalGradingResult result,
        Integer score,
        String promptVersion,
        String model,
        long latencyMillis,
        String error
) {
    public boolean succeeded() {
        return error == null;
    }
}
