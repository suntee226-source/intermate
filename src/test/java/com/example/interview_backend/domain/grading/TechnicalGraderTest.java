package com.example.interview_backend.domain.grading;

import com.example.interview_backend.common.ai.AiChatService;
import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.domain.category.Category;
import com.example.interview_backend.domain.grading.dto.KeyPointJudgement;
import com.example.interview_backend.domain.grading.dto.TechnicalGrading;
import com.example.interview_backend.domain.grading.prompt.TechnicalGradingPromptBuilder;
import com.example.interview_backend.domain.question.Question;
import com.example.interview_backend.domain.question.QuestionDifficulty;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TechnicalGraderTest {

    private static final String VALID = """
            {
              "keyPoints": [
                {"code": "KP1", "coverage": "FULL", "evidence": "지연 로딩이라 쿼리가 N번 더 나갑니다"},
                {"code": "KP2", "coverage": "NONE", "evidence": "해결책을 설명하지 않았습니다"}
              ],
              "misconceptions": [],
              "unlistedConcerns": [],
              "strengths": ["원인을 정확히 설명했습니다."],
              "improvements": ["fetch join 등 해결책을 설명해 보세요."],
              "manipulationAttempt": false
            }
            """;

    private static final String MISSING_KP2 = """
            {"keyPoints": [{"code": "KP1", "coverage": "FULL", "evidence": "근거"}], "manipulationAttempt": false}
            """;

    private final AiChatService aiChatService = mock(AiChatService.class);
    private final TechnicalGrader grader = new TechnicalGrader(
            aiChatService,
            TechnicalGradingPromptBuilder.fromClasspath(),
            new TechnicalGradingValidator(),
            "gpt-5-mini");

    private final Question question = question();

    private static Question question() {
        Question question = Question.technical(new Category("백엔드", null), "N+1 문제란?", "요지",
                QuestionDifficulty.BEGINNER);
        question.addKeyPoint("KP1", "원인", 60);
        question.addKeyPoint("KP2", "해결책", 40);
        return question;
    }

    private static ChatResponse response(String text) {
        return new ChatResponse(List.of(new Generation(new AssistantMessage(text))),
                ChatResponseMetadata.builder().model("gpt-5-mini-2025-08-07").build());
    }

    @Test
    void 구조화_응답을_변환하고_검증해_반환한다() {
        when(aiChatService.callWithJsonSchema(anyString(), anyString(), anyString())).thenReturn(response(VALID));

        TechnicalGrading grading = grader.grade(question, "지원자 답변");

        assertThat(grading.result().keyPoints()).containsExactly(
                new KeyPointJudgement("KP1", Coverage.FULL, "지연 로딩이라 쿼리가 N번 더 나갑니다"),
                new KeyPointJudgement("KP2", Coverage.NONE, "해결책을 설명하지 않았습니다"));
        assertThat(grading.result().improvements()).containsExactly("fetch join 등 해결책을 설명해 보세요.");
        assertThat(grading.promptVersion()).isEqualTo("technical-v3");
        assertThat(grading.model()).isEqualTo("gpt-5-mini-2025-08-07");
        verify(aiChatService, times(1)).callWithJsonSchema(anyString(), anyString(), anyString());
    }

    @Test
    void 채점_프롬프트와_strict_JSON_스키마를_보내고_형식_안내는_프롬프트에_붙이지_않는다() {
        when(aiChatService.callWithJsonSchema(anyString(), anyString(), anyString())).thenReturn(response(VALID));
        ArgumentCaptor<String> system = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> user = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> schema = ArgumentCaptor.forClass(String.class);

        grader.grade(question, "지원자 답변");

        verify(aiChatService).callWithJsonSchema(system.capture(), user.capture(), schema.capture());
        assertThat(system.getValue()).contains("채점관");
        assertThat(user.getValue())
                .contains("<candidate_answer>\n지원자 답변\n</candidate_answer>")
                .doesNotContain("\"keyPoints\"");
        assertThat(schema.getValue()).contains("\"keyPoints\"", "\"coverage\"", "\"manipulationAttempt\"");
    }

    @Test
    void JSON이_아니면_1회_재시도한다() {
        when(aiChatService.callWithJsonSchema(anyString(), anyString(), anyString()))
                .thenReturn(response("죄송하지만 채점할 수 없습니다"))
                .thenReturn(response(VALID));

        TechnicalGrading grading = grader.grade(question, "답변");

        assertThat(grading.result().keyPoints()).hasSize(2);
        verify(aiChatService, times(2)).callWithJsonSchema(anyString(), anyString(), anyString());
    }

    @Test
    void 채점_기준과_맞지_않으면_1회_재시도한다() {
        when(aiChatService.callWithJsonSchema(anyString(), anyString(), anyString()))
                .thenReturn(response(MISSING_KP2))
                .thenReturn(response(VALID));

        TechnicalGrading grading = grader.grade(question, "답변");

        assertThat(grading.result().keyPoints()).hasSize(2);
        verify(aiChatService, times(2)).callWithJsonSchema(anyString(), anyString(), anyString());
    }

    @Test
    void 재시도도_실패하면_AI_INVALID_RESPONSE() {
        when(aiChatService.callWithJsonSchema(anyString(), anyString(), anyString()))
                .thenReturn(response(MISSING_KP2))
                .thenReturn(response(""));

        assertThatThrownBy(() -> grader.grade(question, "답변"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.AI_INVALID_RESPONSE);
        verify(aiChatService, times(TechnicalGrader.MAX_ATTEMPTS)).callWithJsonSchema(anyString(), anyString(), anyString());
    }

    @Test
    void 요청_자체가_실패하면_재시도하지_않는다() {
        when(aiChatService.callWithJsonSchema(anyString(), anyString(), anyString()))
                .thenThrow(new BusinessException(ErrorCode.AI_REQUEST_FAILED));

        assertThatThrownBy(() -> grader.grade(question, "답변"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.AI_REQUEST_FAILED);
        verify(aiChatService, times(1)).callWithJsonSchema(anyString(), anyString(), anyString());
    }

    @Test
    void 응답에_모델명이_없으면_설정값을_쓴다() {
        when(aiChatService.callWithJsonSchema(anyString(), anyString(), anyString())).thenReturn(
                new ChatResponse(List.of(new Generation(new AssistantMessage(VALID)))));

        assertThat(grader.grade(question, "답변").model()).isEqualTo("gpt-5-mini");
    }
}
