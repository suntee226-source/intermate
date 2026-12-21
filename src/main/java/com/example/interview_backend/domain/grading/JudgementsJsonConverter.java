package com.example.interview_backend.domain.grading;

import com.example.interview_backend.domain.grading.dto.Judgements;
import com.example.interview_backend.domain.grading.dto.TechnicalGradingResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class JudgementsJsonConverter {

    private final JsonMapper jsonMapper;

    public String toJson(TechnicalGradingResult result) {
        return jsonMapper.writeValueAsString(Judgements.from(result));
    }

    public Judgements fromJson(String json) {
        return jsonMapper.readValue(json, Judgements.class);
    }
}
