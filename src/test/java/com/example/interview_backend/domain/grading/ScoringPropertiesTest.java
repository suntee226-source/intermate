package com.example.interview_backend.domain.grading;

import com.example.interview_backend.domain.grading.config.GradingConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class ScoringPropertiesTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(GradingConfig.class);

    @Test
    void 설정이_모두_있으면_정상_기동한다() {
        runner.withPropertyValues(
                "grading.scoring.policy-version=scoring-v1",
                "grading.scoring.coverage.full=1.0",
                "grading.scoring.coverage.partial=0.5",
                "grading.scoring.coverage.none=0.0"
        ).run(context -> {
            assertThat(context).hasNotFailed();
            ScoringProperties properties = context.getBean(ScoringProperties.class);
            assertThat(properties.getCoverage()).containsEntry(Coverage.PARTIAL, new BigDecimal("0.5"));
        });
    }

    @Test
    void coverage_계수가_하나라도_빠지면_기동에_실패한다() {
        runner.withPropertyValues(
                "grading.scoring.policy-version=scoring-v1",
                "grading.scoring.coverage.full=1.0",
                "grading.scoring.coverage.none=0.0"
        ).run(context -> assertThat(context).hasFailed()
                .getFailure().rootCause().hasMessageContaining("coverageComplete"));
    }

    @Test
    void coverage_설정이_없으면_기동에_실패한다() {
        runner.withPropertyValues("grading.scoring.policy-version=scoring-v1")
                .run(context -> assertThat(context).hasFailed()
                        .getFailure().rootCause().hasMessageContaining("coverage"));
    }

    @Test
    void 꼬리_질문_만회_비율은_기본값이_0_5이고_설정할_수_있다() {
        runner.withPropertyValues(
                "grading.scoring.policy-version=scoring-v1",
                "grading.scoring.coverage.full=1.0",
                "grading.scoring.coverage.partial=0.5",
                "grading.scoring.coverage.none=0.0"
        ).run(context -> assertThat(context.getBean(ScoringProperties.class).getFollowUpRecoveryRatio())
                .isEqualByComparingTo("0.5"));
        runner.withPropertyValues(
                "grading.scoring.policy-version=scoring-v1",
                "grading.scoring.coverage.full=1.0",
                "grading.scoring.coverage.partial=0.5",
                "grading.scoring.coverage.none=0.0",
                "grading.scoring.follow-up-recovery-ratio=1"
        ).run(context -> assertThat(context.getBean(ScoringProperties.class).getFollowUpRecoveryRatio())
                .isEqualByComparingTo("1"));
    }

    @Test
    void 꼬리_질문_만회_비율이_0에서_1_밖이면_기동에_실패한다() {
        for (String ratio : new String[]{"-0.1", "1.1"}) {
            runner.withPropertyValues(
                    "grading.scoring.policy-version=scoring-v1",
                    "grading.scoring.coverage.full=1.0",
                    "grading.scoring.coverage.partial=0.5",
                    "grading.scoring.coverage.none=0.0",
                    "grading.scoring.follow-up-recovery-ratio=" + ratio
            ).run(context -> assertThat(context).hasFailed()
                    .getFailure().rootCause().hasMessageContaining("followUpRecoveryRatio"));
        }
    }

    @Test
    void 정책_버전이_없으면_기동에_실패한다() {
        runner.withPropertyValues(
                "grading.scoring.coverage.full=1.0",
                "grading.scoring.coverage.partial=0.5",
                "grading.scoring.coverage.none=0.0"
        ).run(context -> assertThat(context).hasFailed()
                .getFailure().rootCause().hasMessageContaining("policyVersion"));
    }
}
