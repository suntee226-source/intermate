package com.example.interview_backend.domain.grading.dto;

import com.example.interview_backend.domain.grading.Coverage;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class TechnicalGradingResultTest {

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Test
    void 모델이_목록_필드를_생략하면_빈_목록으로_받는다() {
        String json = """
                {
                  "keyPoints": [{"code": "KP1", "coverage": "FULL", "evidence": "근거"}],
                  "manipulationAttempt": false
                }
                """;

        TechnicalGradingResult result = jsonMapper.readValue(json, TechnicalGradingResult.class);

        assertThat(result.keyPoints()).containsExactly(new KeyPointJudgement("KP1", Coverage.FULL, "근거"));
        assertThat(result.misconceptions()).isEmpty();
        assertThat(result.unlistedConcerns()).isEmpty();
        assertThat(result.strengths()).isEmpty();
        assertThat(result.improvements()).isEmpty();
    }

    @Test
    void 모델이_목록에_null을_보내도_빈_목록으로_받는다() {
        String json = """
                {"keyPoints": null, "misconceptions": null, "manipulationAttempt": true}
                """;

        TechnicalGradingResult result = jsonMapper.readValue(json, TechnicalGradingResult.class);

        assertThat(result.keyPoints()).isEmpty();
        assertThat(result.misconceptions()).isEmpty();
        assertThat(result.manipulationAttempt()).isTrue();
    }
}
