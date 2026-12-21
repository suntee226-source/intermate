package com.example.interview_backend.domain.grading;

import com.example.interview_backend.domain.grading.dto.DetectedMisconception;
import com.example.interview_backend.domain.grading.dto.Judgements;
import com.example.interview_backend.domain.grading.dto.KeyPointJudgement;
import com.example.interview_backend.domain.grading.dto.TechnicalGradingResult;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class JudgementsJsonConverterTest {

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final JudgementsJsonConverter converter = new JudgementsJsonConverter(jsonMapper);

    private TechnicalGradingResult sample() {
        return new TechnicalGradingResult(
                List.of(new KeyPointJudgement("KP1", Coverage.FULL, "근거1"),
                        new KeyPointJudgement("KP2", Coverage.PARTIAL, "근거2")),
                List.of(new DetectedMisconception("MC1", "오개념 근거")),
                List.of("기준 외 문제"),
                List.of("잘한 점"),
                List.of("보완할 점"),
                true);
    }

    @Test
    void 기준별_code_판정_근거가_JSON에_담긴다() {
        JsonNode root = jsonMapper.readTree(converter.toJson(sample()));

        assertThat(root.get("keyPoints")).hasSize(2);
        assertThat(root.at("/keyPoints/0/code").asString()).isEqualTo("KP1");
        assertThat(root.at("/keyPoints/0/coverage").asString()).isEqualTo("FULL");
        assertThat(root.at("/keyPoints/0/evidence").asString()).isEqualTo("근거1");
        assertThat(root.at("/keyPoints/1/coverage").asString()).isEqualTo("PARTIAL");
        assertThat(root.at("/misconceptions/0/code").asString()).isEqualTo("MC1");
        assertThat(root.at("/misconceptions/0/evidence").asString()).isEqualTo("오개념 근거");
        assertThat(root.at("/unlistedConcerns/0").asString()).isEqualTo("기준 외 문제");
    }

    @Test
    void 판정이_아닌_필드는_저장하지_않는다() {
        JsonNode root = jsonMapper.readTree(converter.toJson(sample()));

        assertThat(root.propertyNames())
                .containsExactlyInAnyOrder("keyPoints", "misconceptions", "unlistedConcerns");
        assertThat(root.at("/keyPoints/0").propertyNames())
                .containsExactlyInAnyOrder("code", "coverage", "evidence");
    }

    @Test
    void 저장한_JSON을_다시_읽으면_같은_값이다() {
        String json = converter.toJson(sample());

        Judgements restored = converter.fromJson(json);

        assertThat(restored).isEqualTo(Judgements.from(sample()));
    }

    @Test
    void 목록이_null이면_빈_배열로_저장한다() {
        TechnicalGradingResult result = new TechnicalGradingResult(
                List.of(new KeyPointJudgement("KP1", Coverage.NONE, "")),
                null, null, List.of(), List.of(), false);

        JsonNode root = jsonMapper.readTree(converter.toJson(result));

        assertThat(root.get("misconceptions").isArray()).isTrue();
        assertThat(root.get("misconceptions")).isEmpty();
        assertThat(root.get("unlistedConcerns").isArray()).isTrue();
        assertThat(root.get("unlistedConcerns")).isEmpty();
    }
}
