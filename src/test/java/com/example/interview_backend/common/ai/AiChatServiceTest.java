package com.example.interview_backend.common.ai;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiChatServiceTest {

    // prompt().user(..).call().content() 처럼 체인으로 호출하므로 deep stub 사용
    private final ChatClient chatClient = mock(ChatClient.class, RETURNS_DEEP_STUBS);

    @Test
    void 기본_프롬프트로_질문하면_응답을_반환한다() {
        when(chatClient.prompt().user("질문").call().content()).thenReturn("답변");
        AiChatService service = new AiChatService(chatClient, "sk-test");

        assertThat(service.chat("질문")).isEqualTo("답변");
    }

    @Test
    void system_프롬프트를_주면_함께_전달한다() {
        when(chatClient.prompt().system("면접관 역할").user("질문").call().content()).thenReturn("답변");
        AiChatService service = new AiChatService(chatClient, "sk-test");

        assertThat(service.chat("면접관 역할", "질문")).isEqualTo("답변");
    }

    @Test
    void API_키가_없으면_OpenAI를_호출하지_않고_실패한다() {
        AiChatService service = new AiChatService(chatClient, AiChatService.NOT_CONFIGURED);

        assertThatThrownBy(() -> service.chat("질문"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.AI_NOT_CONFIGURED);
        verify(chatClient.prompt(), never()).user(anyString());
    }

    @Test
    void OpenAI_호출이_실패하면_AI_REQUEST_FAILED로_변환한다() {
        when(chatClient.prompt().user("질문").call()).thenThrow(new RuntimeException("429 Too Many Requests"));
        AiChatService service = new AiChatService(chatClient, "sk-test");

        assertThatThrownBy(() -> service.chat("질문"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.AI_REQUEST_FAILED);
    }

    @Test
    void call은_ChatResponse를_그대로_반환한다() {
        ChatResponse response = new ChatResponse(List.of(new Generation(new AssistantMessage("답변"))));
        when(chatClient.prompt().system("채점관").user("질문").call().chatResponse()).thenReturn(response);
        AiChatService service = new AiChatService(chatClient, "sk-test");

        assertThat(service.call("채점관", "질문")).isSameAs(response);
    }

    @Test
    void callWithJsonSchema는_strict_JSON_스키마_응답_형식을_요청한다() {
        ChatResponse response = new ChatResponse(List.of(new Generation(new AssistantMessage("{}"))));
        ChatClient.ChatClientRequestSpec request = chatClient.prompt().system("채점관").user("질문");
        when(request.options(any(OpenAiChatOptions.Builder.class)).call().chatResponse()).thenReturn(response);
        AiChatService service = new AiChatService(chatClient, "sk-test");

        assertThat(service.callWithJsonSchema("채점관", "질문", "{\"type\":\"object\"}")).isSameAs(response);

        ArgumentCaptor<OpenAiChatOptions.Builder> options = ArgumentCaptor.forClass(OpenAiChatOptions.Builder.class);
        // when(...)으로 스텁을 만들 때의 호출도 한 번으로 세어지므로 마지막(실제) 호출 인자를 본다
        verify(request, atLeastOnce()).options(options.capture());
        OpenAiChatModel.ResponseFormat format = options.getValue().build().getResponseFormat();
        assertThat(format.getType()).isEqualTo(OpenAiChatModel.ResponseFormat.Type.JSON_SCHEMA);
        assertThat(format.getJsonSchema()).isEqualTo("{\"type\":\"object\"}");
        assertThat(format.getStrict()).isTrue();
    }

    @Test
    void 채점_추론_강도가_설정되면_함께_보내고_비어_있으면_보내지_않는다() {
        assertThat(sentReasoningEffort(new AiChatService(chatClient, "sk-test", " low "))).isEqualTo("low");
        assertThat(sentReasoningEffort(new AiChatService(chatClient, "sk-test", ""))).isNull();
    }

    private String sentReasoningEffort(AiChatService service) {
        ChatClient.ChatClientRequestSpec request = chatClient.prompt().system("채점관").user("질문");
        org.mockito.Mockito.clearInvocations(request);
        service.callWithJsonSchema("채점관", "질문", "{\"type\":\"object\"}");
        ArgumentCaptor<OpenAiChatOptions.Builder> options = ArgumentCaptor.forClass(OpenAiChatOptions.Builder.class);
        verify(request, atLeastOnce()).options(options.capture());
        return options.getValue().build().getReasoningEffort();
    }

    @Test
    void callWithJsonSchema도_API_키가_없으면_호출하지_않는다() {
        AiChatService service = new AiChatService(chatClient, AiChatService.NOT_CONFIGURED);

        assertThatThrownBy(() -> service.callWithJsonSchema("채점관", "질문", "{}"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.AI_NOT_CONFIGURED);
    }

    @Test
    void call도_호출이_실패하면_AI_REQUEST_FAILED로_변환한다() {
        when(chatClient.prompt().system("채점관").user("질문").call()).thenThrow(new RuntimeException("timeout"));
        AiChatService service = new AiChatService(chatClient, "sk-test");

        assertThatThrownBy(() -> service.call("채점관", "질문"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.AI_REQUEST_FAILED);
    }

    @Test
    void 응답이_비어_있으면_AI_EMPTY_RESPONSE로_실패한다() {
        when(chatClient.prompt().user("질문").call().content()).thenReturn(" ");
        AiChatService service = new AiChatService(chatClient, "sk-test");

        assertThatThrownBy(() -> service.chat("질문"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.AI_EMPTY_RESPONSE);
    }
}
