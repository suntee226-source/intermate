package com.example.interview_backend.domain.grading;

import com.example.interview_backend.common.ai.AiChatService;
import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.domain.grading.dto.TechnicalGrading;
import com.example.interview_backend.domain.grading.dto.TechnicalGradingResult;
import com.example.interview_backend.domain.grading.prompt.GradingPrompt;
import com.example.interview_backend.domain.grading.prompt.TechnicalGradingPromptBuilder;
import com.example.interview_backend.domain.question.Question;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 기술 질문 답변을 AI로 판정한다.
 * 프롬프트 조립 → AI 호출(OpenAI strict JSON 스키마 구조화 출력) → 응답 검증 순으로 진행하고,
 * 응답 형식이 틀리거나 채점 기준과 맞지 않으면 1회 재시도한다.
 * 점수는 계산하지 않는다 (ScoreCalculator 담당).
 */
@Slf4j
@Service
public class TechnicalGrader {

    static final int MAX_ATTEMPTS = 2;

    private final AiChatService aiChatService;
    private final TechnicalGradingPromptBuilder promptBuilder;
    private final TechnicalGradingValidator validator;
    private final BeanOutputConverter<TechnicalGradingResult> outputConverter;
    private final String jsonSchema;
    private final String configuredModel;

    public TechnicalGrader(AiChatService aiChatService,
                           TechnicalGradingPromptBuilder promptBuilder,
                           TechnicalGradingValidator validator,
                           @Value("${spring.ai.openai.chat.model:unknown}") String configuredModel) {
        this.aiChatService = aiChatService;
        this.promptBuilder = promptBuilder;
        this.validator = validator;
        this.outputConverter = new BeanOutputConverter<>(TechnicalGradingResult.class);
        this.jsonSchema = outputConverter.getJsonSchema();
        this.configuredModel = configuredModel;
    }

    public TechnicalGrading grade(Question question, String answer) {
        GradingPrompt prompt = promptBuilder.build(question, answer);

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            // 요청 자체의 실패(인증·Rate Limit·타임아웃)는 SDK가 이미 재시도했으므로 여기서 다시 시도하지 않는다
            // 형식은 strict JSON 스키마가 보장하고, 채점 기준과 맞는지(누락·중복·없는 code)는 validator가 본다
            ChatResponse response = aiChatService.callWithJsonSchema(prompt.system(), prompt.user(), jsonSchema);

            try {
                TechnicalGradingResult result = parse(response);
                List<String> errors = validator.validate(result, question.getCriteria());
                if (errors.isEmpty()) {
                    return new TechnicalGrading(result, prompt.version(), modelOf(response));
                }
                log.warn("AI 채점 응답 검증 실패 (questionId={}, 시도 {}/{}): {}",
                        question.getId(), attempt, MAX_ATTEMPTS, errors);
            } catch (RuntimeException e) {
                log.warn("AI 채점 응답 변환 실패 (questionId={}, 시도 {}/{}): {}",
                        question.getId(), attempt, MAX_ATTEMPTS, e.getMessage());
            }
        }
        throw new BusinessException(ErrorCode.AI_INVALID_RESPONSE);
    }

    private TechnicalGradingResult parse(ChatResponse response) {
        Generation generation = response == null ? null : response.getResult();
        String text = generation == null ? null : generation.getOutput().getText();
        if (!StringUtils.hasText(text)) {
            throw new IllegalStateException("응답이 비어 있습니다");
        }
        return outputConverter.convert(text);
    }

    private String modelOf(ChatResponse response) {
        String model = response.getMetadata().getModel();
        return StringUtils.hasText(model) ? model : configuredModel;
    }
}
