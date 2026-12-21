package com.example.interview_backend.domain.grading;

import com.example.interview_backend.domain.interview.entity.InterviewAnswer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

/**
 * 면접 세션 총점(0~100)을 계산한다.
 * <p>
 * 세션 총점은 메인 질문 칸 점수의 평균이다. 메인 질문 칸 점수는 메인 답변 점수에
 * 꼬리 답변으로 되찾은 점수를 더한 값이다.
 * <pre>
 * 칸 점수 = 메인 + (만점 − 메인) × 만회 비율 × 꼬리 / 만점
 * </pre>
 * 꼬리 질문은 메인에서 놓친 점수를 만회하는 기회일 뿐 점수를 깎지 않는다.
 * 꼬리 질문은 KP를 빠뜨렸을 때 출제되므로, 깎는 방식이면 같은 약점을 두 번 감점하게 된다.
 */
@Component
@RequiredArgsConstructor
public class SessionScoreCalculator {

    private final ScoringProperties scoringProperties;

    public int calculate(List<InterviewAnswer> answers) {
        List<InterviewAnswer> mains = answers.stream()
                .filter(a -> !a.isFollowUp())
                .toList();
        if (mains.isEmpty()) {
            throw new IllegalArgumentException("총점을 계산할 메인 답변이 없습니다.");
        }

        BigDecimal sum = mains.stream()
                .map(main -> slotScore(main, followUpOf(main, answers)))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(mains.size()), 0, RoundingMode.HALF_UP).intValue();
    }

    private BigDecimal slotScore(InterviewAnswer main, Optional<InterviewAnswer> followUp) {
        BigDecimal mainScore = scoreOf(main);
        if (followUp.isEmpty()) {
            return mainScore;
        }
        BigDecimal maxScore = BigDecimal.valueOf(scoringProperties.getMaxScore());
        BigDecimal recovered = maxScore.subtract(mainScore)
                .multiply(scoringProperties.getFollowUpRecoveryRatio())
                .multiply(scoreOf(followUp.get()))
                .divide(maxScore, 10, RoundingMode.HALF_UP);
        return mainScore.add(recovered);
    }

    private static Optional<InterviewAnswer> followUpOf(InterviewAnswer main, List<InterviewAnswer> answers) {
        return answers.stream().filter(a -> a.isFollowUpOf(main)).findFirst();
    }

    private static BigDecimal scoreOf(InterviewAnswer answer) {
        if (answer.getScore() == null) {
            throw new IllegalStateException("채점되지 않은 답변이 있습니다: " + answer.getId());
        }
        return BigDecimal.valueOf(answer.getScore());
    }
}
