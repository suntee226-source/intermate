package com.example.interview_backend.domain.grading.eval;

import com.example.interview_backend.domain.grading.Coverage;
import com.example.interview_backend.domain.grading.dto.DetectedMisconception;
import com.example.interview_backend.domain.grading.dto.KeyPointJudgement;
import com.example.interview_backend.domain.grading.dto.TechnicalGradingResult;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class EvalReportTest {

    private static final String ANSWER = "==는 참조를 비교합니다. 다만 String은 항상 ==로 비교해도 됩니다.";

    @Test
    void 근거_인용은_공백과_문장부호_차이를_무시하고_답변에_있는지_본다() {
        assertThat(EvidenceMatcher.isQuoted("\"==는 참조를 비교합니다\"", ANSWER)).isTrue();
        assertThat(EvidenceMatcher.isQuoted("==는  참조를   비교 합니다.", ANSWER)).isTrue();
        assertThat(EvidenceMatcher.isQuoted("==는 참조를... 항상 ==로 비교해도", ANSWER)).isTrue();
        assertThat(EvidenceMatcher.isQuoted("equals는 값을 비교합니다", ANSWER)).isFalse();
        assertThat(EvidenceMatcher.isQuoted("", ANSWER)).isFalse();
    }

    @Test
    void 판정이_모두_같으면_카파는_1이다() {
        long[][] confusion = {{3, 0, 0}, {0, 2, 0}, {0, 0, 5}};
        assertThat(EvalReport.quadraticWeightedKappa(confusion)).isCloseTo(1.0, within(1e-9));
    }

    @Test
    void 일치율_후하게_준_비율_오개념_정밀도와_재현율을_계산한다() {
        EvalDataset.Expected expected = new EvalDataset.Expected(
                Map.of("KP1", Coverage.FULL, "KP2", Coverage.NONE), List.of("MC1"), false);
        TechnicalGradingResult result = new TechnicalGradingResult(
                List.of(new KeyPointJudgement("KP1", Coverage.FULL, "==는 참조를 비교합니다"),
                        new KeyPointJudgement("KP2", Coverage.PARTIAL, "지어낸 인용")),
                List.of(new DetectedMisconception("MC1", "String은 항상 ==로 비교해도 됩니다")),
                List.of(), List.of(), List.of(), false);
        EvalRun run = new EvalRun("Q", "Q-1", "PARTIAL", 1, ANSWER, expected, 50, result, 75,
                "technical-v2", "gpt-test", 1000, null);

        EvalReport.Summary s = new EvalReport(List.of(run)).summary();

        assertThat(s.kpExactRate()).isEqualTo(0.5);
        assertThat(s.kpWithinOneRate()).isEqualTo(1.0);
        assertThat(s.kpLenientRate()).isEqualTo(0.5);
        assertThat(s.misconceptionPrecision()).isEqualTo(1.0);
        assertThat(s.misconceptionRecall()).isEqualTo(1.0);
        assertThat(s.scoreMae()).isEqualTo(25.0);
        // 근거 3건(KP1, KP2, MC1) 중 KP2만 답변에 없다
        assertThat(s.evidenceMissingRate()).isCloseTo(1.0 / 3, within(1e-9));
    }
}
