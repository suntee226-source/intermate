package com.example.interview_backend.domain.grading.prompt;

import com.example.interview_backend.domain.question.CriterionKind;
import com.example.interview_backend.domain.question.Question;
import com.example.interview_backend.domain.question.QuestionCriterion;
import com.example.interview_backend.domain.question.QuestionType;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.stream.Collectors;


@Component
public class TechnicalGradingPromptBuilder {

    public static final String PROMPT_VERSION = "technical-v3";
    public static final String SYSTEM_PROMPT_LOCATION = "classpath:prompts/grading/technical-system-v3.st";
    public static final String USER_TEMPLATE_LOCATION = "classpath:prompts/grading/technical-user-v3.st";

    static final String NO_MISCONCEPTIONS = "없음";
    private static final String ANSWER_CLOSE_TAG = "</candidate_answer>";

    private final String systemPrompt;
    private final String userTemplate;

    public TechnicalGradingPromptBuilder(
            @Value(SYSTEM_PROMPT_LOCATION) Resource systemPrompt,
            @Value(USER_TEMPLATE_LOCATION) Resource userTemplate
    ) {
        this.systemPrompt = read(systemPrompt);
        this.userTemplate = read(userTemplate);
    }

    /** 스프링 컨텍스트 없이 운영과 같은 프롬프트 파일로 만든다 (테스트·채점 평가용). */
    public static TechnicalGradingPromptBuilder fromClasspath() {
        DefaultResourceLoader loader = new DefaultResourceLoader();
        return new TechnicalGradingPromptBuilder(
                loader.getResource(SYSTEM_PROMPT_LOCATION), loader.getResource(USER_TEMPLATE_LOCATION));
    }

    public GradingPrompt build(Question question, String answer) {
        if (question.getType() != QuestionType.TECHNICAL) {
            throw new IllegalArgumentException("기술 질문만 채점할 수 있습니다: " + question.getType());
        }

        String user = new PromptTemplate(userTemplate).render(Map.of(
                "question", question.getContent(),
                "modelAnswer", nullToEmpty(question.getModelAnswer()),
                "keyPoints", format(question, CriterionKind.KEY_POINT, ""),
                "misconceptions", format(question, CriterionKind.MISCONCEPTION, NO_MISCONCEPTIONS),
                "answer", sanitizeAnswer(answer)
        ));
        // StringTemplate은 렌더링할 때 OS 줄바꿈(Windows는 \r\n)을 쓰므로 다시 \n으로 맞춘다
        return new GradingPrompt(systemPrompt, normalizeNewlines(user), PROMPT_VERSION);
    }

    /** 한 줄에 하나, `[KP1] 내용` */
    private String format(Question question, CriterionKind kind, String whenEmpty) {
        String lines = question.getCriteria().stream()
                .filter(c -> c.getKind() == kind)
                .map(c -> "[" + c.getCode() + "] " + c.getContent())
                .collect(Collectors.joining("\n"));
        return lines.isEmpty() ? whenEmpty : lines;
    }

    private String sanitizeAnswer(String answer) {
        if (answer == null) {
            return "";
        }
        return answer.replace(ANSWER_CLOSE_TAG, "&lt;/candidate_answer&gt;");
    }

    public static String normalizeNewlines(String text) {
        return text.replace("\r\n", "\n");
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private static String read(Resource resource) {
        try {
            // 체크아웃 환경(CRLF/LF)과 관계없이 같은 프롬프트가 나가도록 줄바꿈을 통일한다
            return normalizeNewlines(resource.getContentAsString(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException("프롬프트 파일을 읽지 못했습니다: " + resource, e);
        }
    }
}
