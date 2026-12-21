package com.example.interview_backend.domain.grading;

import com.example.interview_backend.domain.grading.dto.KeyPointJudgement;
import com.example.interview_backend.domain.question.Question;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * 메인 답변의 KP 판정으로 출제할 꼬리 질문 하나를 고른다.
 * <ol>
 *     <li>NONE(전혀 언급 안 함)인 KP를 조건으로 가진 꼬리 질문</li>
 *     <li>없으면 PARTIAL(일부만 언급)인 KP를 조건으로 가진 꼬리 질문</li>
 *     <li>없으면 조건 없는 꼬리 질문</li>
 * </ol>
 * 같은 단계에 여럿이면 followUpOrder가 앞선 것을 고른다. 비활성(검수 전) 꼬리 질문은 고르지 않는다.
 */
public final class FollowUpSelector {

    private FollowUpSelector() {
    }

    public static Optional<Question> select(List<Question> followUps, List<KeyPointJudgement> keyPoints) {
        List<Question> candidates = followUps.stream()
                .filter(Question::isActive)
                .sorted(Comparator.comparing(Question::getFollowUpOrder))
                .toList();
        Set<String> missed = codesWith(keyPoints, Coverage.NONE);
        Set<String> partial = codesWith(keyPoints, Coverage.PARTIAL);

        return first(candidates, q -> missed.contains(q.getTriggerCriterionCode()))
                .or(() -> first(candidates, q -> partial.contains(q.getTriggerCriterionCode())))
                .or(() -> first(candidates, q -> q.getTriggerCriterionCode() == null));
    }

    private static Set<String> codesWith(List<KeyPointJudgement> keyPoints, Coverage coverage) {
        return keyPoints.stream()
                .filter(k -> k.coverage() == coverage)
                .map(KeyPointJudgement::code)
                .collect(Collectors.toSet());
    }

    private static Optional<Question> first(List<Question> candidates, Predicate<Question> condition) {
        return candidates.stream().filter(condition).findFirst();
    }
}
