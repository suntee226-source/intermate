package com.example.interview_backend.domain.mypage.dto;

import com.example.interview_backend.domain.grading.Coverage;

import java.util.List;

/**
 * 답변 분석. 채점 판정(judgements)을 화면에 보여줄 수 있게 핵심 포인트 내용과 함께 풀어 둔 것이다.
 *
 * @param keyPoints      질문의 핵심 포인트별로 답변이 얼마나 다뤘는지 (FULL: 충분히 설명, PARTIAL: 일부만 설명, NONE: 다루지 않음)
 * @param misconceptions 답변에서 발견된 오개념
 */
public record AnswerAnalysis(
        List<KeyPointAnalysis> keyPoints,
        List<MisconceptionAnalysis> misconceptions
) {

    public static final AnswerAnalysis EMPTY = new AnswerAnalysis(List.of(), List.of());

    /**
     * @param label    핵심 포인트 내용. 질문의 기준이 바뀌어 찾을 수 없으면 code
     * @param evidence 판정 근거가 된 답변 속 표현. 없으면 null
     */
    public record KeyPointAnalysis(
            String code,
            String label,
            Coverage coverage,
            String evidence
    ) {
    }

    public record MisconceptionAnalysis(
            String code,
            String label,
            String evidence
    ) {
    }
}
