package com.example.interview_backend.common.ai;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.function.Supplier;


@Slf4j
@Service
public class AiChatService {

    static final String NOT_CONFIGURED = "not-configured";

    private final ChatClient chatClient;
    private final boolean configured;
    private final String gradingReasoningEffort;

    public AiChatService(ChatClient chatClient, String apiKey) {
        this(chatClient, apiKey, null);
    }

    /**
     * @param gradingReasoningEffort 채점 호출(callWithJsonSchema)에만 쓰는 추론 강도(지원 값은 모델마다 다르다. 예: low, medium, high).
     *                               비어 있으면 보내지 않는다. gpt-4o-mini처럼 지원하지 않는 모델은 비워야 한다
     */
    @Autowired
    public AiChatService(ChatClient chatClient,
                         @Value("${spring.ai.openai.api-key:" + NOT_CONFIGURED + "}") String apiKey,
                         @Value("${grading.ai.reasoning-effort:}") String gradingReasoningEffort) {
        this.chatClient = chatClient;
        this.configured = StringUtils.hasText(apiKey) && !NOT_CONFIGURED.equals(apiKey);
        this.gradingReasoningEffort = StringUtils.hasText(gradingReasoningEffort) ? gradingReasoningEffort.trim() : null;
    }

    public String chat(String userMessage) {
        return chat(null, userMessage);
    }

    public String chat(String systemPrompt, String userMessage) {
        String content = execute(() -> request(systemPrompt, userMessage).call().content());

        if (!StringUtils.hasText(content)) {
            throw new BusinessException(ErrorCode.AI_EMPTY_RESPONSE);
        }
        return content;
    }

    public ChatResponse call(String systemPrompt, String userMessage) {
        return execute(() -> request(systemPrompt, userMessage).call().chatResponse());
    }

    /**
     * OpenAI 구조화 출력(response_format: json_schema, strict)으로 호출한다.
     * 모델이 스키마를 벗어난 JSON을 만들 수 없으므로, 형식 안내를 프롬프트에 붙이지 않아도 된다.
     * 추론 강도는 grading.ai.reasoning-effort가 있을 때만 보내고, 모델·temperature 등 나머지 옵션은
     * 기본 설정(application.yaml)을 그대로 쓴다.
     *
     * @param jsonSchema 모든 속성이 required이고 additionalProperties가 false인 JSON 스키마 (strict 모드 조건)
     */
    public ChatResponse callWithJsonSchema(String systemPrompt, String userMessage, String jsonSchema) {
        OpenAiChatOptions.Builder options = OpenAiChatOptions.builder()
                .responseFormat(OpenAiChatModel.ResponseFormat.builder()
                        .type(OpenAiChatModel.ResponseFormat.Type.JSON_SCHEMA)
                        .jsonSchema(jsonSchema)
                        .strict(true)
                        .build());
        if (gradingReasoningEffort != null) {
            options.reasoningEffort(gradingReasoningEffort);
        }
        return execute(() -> request(systemPrompt, userMessage).options(options).call().chatResponse());
    }

    private ChatClient.ChatClientRequestSpec request(String systemPrompt, String userMessage) {
        ChatClient.ChatClientRequestSpec request = chatClient.prompt();
        if (StringUtils.hasText(systemPrompt)) {
            request = request.system(systemPrompt);
        }
        return request.user(userMessage);
    }

    private <T> T execute(Supplier<T> call) {
        if (!configured) {
            throw new BusinessException(ErrorCode.AI_NOT_CONFIGURED);
        }
        try {
            return call.get();
        } catch (RuntimeException e) {
            // 인증 오류·Rate Limit·타임아웃 등. 재시도는 SDK(spring.ai.openai.max-retries)가 이미 수행한 뒤다
            log.error("AI 요청 실패: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.AI_REQUEST_FAILED);
        }
    }
}
