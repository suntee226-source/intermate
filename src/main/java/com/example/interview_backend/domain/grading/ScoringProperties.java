package com.example.interview_backend.domain.grading;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Map;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "grading.scoring")
public class ScoringProperties {

    @NotBlank
    private String policyVersion;

    @NotNull
    private Map<Coverage, BigDecimal> coverage;

    private int maxScore = 100;

    private int minScore = 0;

    // 꼬리 질문으로 메인 질문에서 놓친 점수 중 되찾을 수 있는 비율 (0~1)
    @NotNull
    private BigDecimal followUpRecoveryRatio = new BigDecimal("0.5");

    @AssertTrue(message = "grading.scoring.coverage에는 FULL, PARTIAL, NONE 계수가 모두 있어야 합니다")
    public boolean isCoverageComplete() {
        return coverage == null || Arrays.stream(Coverage.values())
                .allMatch(c -> coverage.get(c) != null);
    }

    @AssertTrue(message = "grading.scoring.min-score는 max-score보다 작아야 합니다")
    public boolean isScoreRangeValid() {
        return minScore < maxScore;
    }

    @AssertTrue(message = "grading.scoring.follow-up-recovery-ratio는 0 이상 1 이하여야 합니다")
    public boolean isFollowUpRecoveryRatioValid() {
        return followUpRecoveryRatio == null
                || (followUpRecoveryRatio.signum() >= 0 && followUpRecoveryRatio.compareTo(BigDecimal.ONE) <= 0);
    }
}
