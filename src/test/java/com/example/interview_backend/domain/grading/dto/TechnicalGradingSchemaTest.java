package com.example.interview_backend.domain.grading.dto;

import org.junit.jupiter.api.Test;
import org.springframework.ai.converter.BeanOutputConverter;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 채점 응답의 JSON 스키마를 검사한다.
 * 모델은 스키마의 속성 순서대로 답을 쓰고, OpenAI strict 모드는 스키마 조건이 맞지 않으면 요청을 거절한다.
 */
class TechnicalGradingSchemaTest {

    private final JsonNode schema = JsonMapper.builder().build().readTree(
            new BeanOutputConverter<>(TechnicalGradingResult.class).getJsonSchema());

    @Test
    void 판정을_모두_마친_뒤에_피드백을_쓰는_순서다() {
        assertThat(propertyNames(schema)).containsExactly(
                "manipulationAttempt", "keyPoints", "misconceptions", "unlistedConcerns", "strengths", "improvements");
    }

    @Test
    void 핵심_포인트는_근거를_판정보다_먼저_쓴다() {
        JsonNode keyPoint = schema.get("properties").get("keyPoints").get("items");
        assertThat(propertyNames(keyPoint)).containsExactly("code", "evidence", "coverage");
    }

    @Test
    void 모든_객체가_strict_모드_조건을_만족한다() {
        // strict 모드: 모든 속성이 required에 있고 additionalProperties가 false여야 한다
        List<JsonNode> objects = new ArrayList<>();
        collectObjects(schema, objects);
        assertThat(objects).hasSize(3);
        for (JsonNode object : objects) {
            List<String> required = new ArrayList<>();
            object.get("required").forEach(n -> required.add(n.asString()));
            assertThat(required).containsExactlyInAnyOrderElementsOf(propertyNames(object));
            assertThat(object.get("additionalProperties").asBoolean(true)).isFalse();
        }
    }

    private static void collectObjects(JsonNode node, List<JsonNode> objects) {
        if (node.has("properties")) {
            objects.add(node);
            node.get("properties").forEach(child -> collectObjects(child, objects));
        }
        if (node.has("items")) {
            collectObjects(node.get("items"), objects);
        }
    }

    private static List<String> propertyNames(JsonNode object) {
        return object.get("properties").properties().stream().map(Map.Entry::getKey).toList();
    }
}
