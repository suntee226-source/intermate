package com.example.interview_backend.domain.mypage.service;

import com.example.interview_backend.domain.grading.JudgementsJsonConverter;
import com.example.interview_backend.domain.grading.dto.Judgements;
import com.example.interview_backend.domain.mypage.dto.AnswerAnalysis;
import com.example.interview_backend.domain.mypage.dto.AnswerAnalysis.KeyPointAnalysis;
import com.example.interview_backend.domain.mypage.dto.AnswerAnalysis.MisconceptionAnalysis;
import com.example.interview_backend.domain.question.Question;
import com.example.interview_backend.domain.question.QuestionCriterion;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 저장된 채점 판정(judgements JSON)을 질문의 채점 기준 내용과 합쳐 화면용 답변 분석으로 바꾼다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AnswerAnalysisFactory {

    private final JudgementsJsonConverter judgementsJsonConverter;

    /**
     * 판정이 없거나 읽을 수 없으면 빈 분석을 돌려준다. 질문 기준이 바뀌어 code에 맞는 기준이 없으면 label에 code를 쓴다.
     */
    public AnswerAnalysis create(String judgementsJson, Question question) {
        if (judgementsJson == null || judgementsJson.isBlank()) {
            return AnswerAnalysis.EMPTY;
        }
        Judgements judgements;
        try {
            judgements = judgementsJsonConverter.fromJson(judgementsJson);
        } catch (RuntimeException e) {
            log.warn("채점 판정을 읽지 못해 빈 답변 분석을 돌려줍니다. questionId={}", question.getId(), e);
            return AnswerAnalysis.EMPTY;
        }

        Map<String, String> labels = question.getCriteria().stream()
                .collect(Collectors.toMap(QuestionCriterion::getCode, QuestionCriterion::getContent, (a, b) -> a));
        Function<String, String> label = code -> labels.getOrDefault(code, code);

        return new AnswerAnalysis(
                judgements.keyPoints().stream()
                        .map(k -> new KeyPointAnalysis(k.code(), label.apply(k.code()), k.coverage(), blankToNull(k.evidence())))
                        .toList(),
                judgements.misconceptions().stream()
                        .map(m -> new MisconceptionAnalysis(m.code(), label.apply(m.code()), blankToNull(m.evidence())))
                        .toList());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
