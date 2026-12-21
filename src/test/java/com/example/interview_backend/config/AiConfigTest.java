package com.example.interview_backend.config;

import com.example.interview_backend.common.ai.AiChatService;
import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.model.chat.client.autoconfigure.ChatClientAutoConfiguration;
import org.springframework.ai.model.openai.autoconfigure.OpenAiChatAutoConfiguration;
import org.springframework.ai.model.openai.autoconfigure.OpenAiEmbeddingAutoConfiguration;
import org.springframework.ai.model.tool.autoconfigure.ToolCallingAutoConfiguration;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 실제 application.yaml 을 읽어 Spring AI 자동 설정이 의도대로 구성되는지 확인한다.
 * DB 없이 AI 관련 빈만 띄우며, OpenAI 를 실제로 호출하지 않는다.
 */
class AiConfigTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer())
            .withConfiguration(AutoConfigurations.of(
                    ToolCallingAutoConfiguration.class,
                    OpenAiChatAutoConfiguration.class,
                    OpenAiEmbeddingAutoConfiguration.class,
                    ChatClientAutoConfiguration.class))
            .withUserConfiguration(AiConfig.class, AiChatService.class);

    @Test
    void API_키가_없어도_컨텍스트가_뜨고_AI_호출만_실패한다() {
        contextRunner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).hasSingleBean(ChatClient.class);
            assertThat(context.getBean(ChatModel.class)).isInstanceOf(OpenAiChatModel.class);

            assertThatThrownBy(() -> context.getBean(AiChatService.class).chat("질문"))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode").isEqualTo(ErrorCode.AI_NOT_CONFIGURED);
        });
    }

    @Test
    void 채팅_외_OpenAI_모델은_등록하지_않는다() {
        contextRunner.run(context -> assertThat(context).doesNotHaveBean(EmbeddingModel.class));
    }

    @Test
    void 채팅_모델은_환경변수로_바꿀_수_있다() {
        contextRunner
                .withPropertyValues("OPENAI_API_KEY=sk-test", "OPENAI_CHAT_MODEL=gpt-test-model")
                .run(context -> {
                    OpenAiChatModel chatModel = context.getBean(OpenAiChatModel.class);
                    assertThat(chatModel.getOptions().getModel()).isEqualTo("gpt-test-model");
                });
    }
}
