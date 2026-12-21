package com.example.interview_backend.domain.grading;

import com.example.interview_backend.domain.grading.dto.DetectedMisconception;
import com.example.interview_backend.domain.grading.dto.KeyPointJudgement;
import com.example.interview_backend.domain.grading.dto.TechnicalGradingResult;
import com.example.interview_backend.domain.question.CriterionKind;
import com.example.interview_backend.domain.question.QuestionCriterion;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * 모델 응답이 채점 기준과 맞는지 검사한다. 통과한 결과만 ScoreCalculator로 넘긴다.
 * 문제를 모두 모아 반환하며, 빈 목록이면 통과다.
 */
@Component
public class TechnicalGradingValidator {

    public List<String> validate(TechnicalGradingResult result, List<QuestionCriterion> criteria) {
        List<String> errors = new ArrayList<>();
        validateKeyPoints(result.keyPoints(), codesOf(criteria, CriterionKind.KEY_POINT), errors);
        validateMisconceptions(result.misconceptions(), codesOf(criteria, CriterionKind.MISCONCEPTION), errors);
        return errors;
    }

    private void validateKeyPoints(List<KeyPointJudgement> judgements, Set<String> expected, List<String> errors) {
        Set<String> seen = new HashSet<>();
        for (KeyPointJudgement judgement : judgements) {
            if (judgement == null) {
                errors.add("keyPoints에 null 항목이 있습니다");
                continue;
            }
            String code = judgement.code();
            if (!expected.contains(code)) {
                errors.add("채점 기준에 없는 핵심 포인트 code: " + code);
            } else if (!seen.add(code)) {
                errors.add("핵심 포인트 code 중복: " + code);
            }
            if (judgement.coverage() == null) {
                errors.add("coverage 누락: " + code);
            }
            
            if (judgement.coverage() != Coverage.NONE && !StringUtils.hasText(judgement.evidence())) {
                errors.add("evidence 누락: " + code);
            }
        }

        Set<String> missing = new TreeSet<>(expected);
        missing.removeAll(seen);
        if (!missing.isEmpty()) {
            errors.add("판정이 누락된 핵심 포인트: " + missing);
        }
    }

    private void validateMisconceptions(List<DetectedMisconception> detected, Set<String> expected, List<String> errors) {
        Set<String> seen = new HashSet<>();
        for (DetectedMisconception misconception : detected) {
            if (misconception == null) {
                errors.add("misconceptions에 null 항목이 있습니다");
                continue;
            }
            String code = misconception.code();
            if (!expected.contains(code)) {
                errors.add("채점 기준에 없는 오개념 code: " + code);
            } else if (!seen.add(code)) {
                errors.add("오개념 code 중복: " + code);
            }
            if (!StringUtils.hasText(misconception.evidence())) {
                errors.add("evidence 누락: " + code);
            }
        }
    }

    private static Set<String> codesOf(List<QuestionCriterion> criteria, CriterionKind kind) {
        return criteria.stream()
                .filter(c -> c.getKind() == kind)
                .map(QuestionCriterion::getCode)
                .collect(Collectors.toSet());
    }
}
