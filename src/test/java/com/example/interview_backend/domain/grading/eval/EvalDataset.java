package com.example.interview_backend.domain.grading.eval;

import com.example.interview_backend.domain.category.Category;
import com.example.interview_backend.domain.grading.Coverage;
import com.example.interview_backend.domain.grading.dto.DetectedMisconception;
import com.example.interview_backend.domain.grading.dto.KeyPointJudgement;
import com.example.interview_backend.domain.grading.dto.TechnicalGradingResult;
import com.example.interview_backend.domain.question.Question;
import com.example.interview_backend.domain.question.QuestionDifficulty;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;

/**
 * 채점 평가 세트 (src/test/resources/grading-eval/*.json).
 * 질문·채점 기준과, 지원자 답변마다 사람이 정한 기대 판정(expected)을 담는다.
 */
public record EvalDataset(String version, String description, List<EvalQuestion> questions) {

    public static EvalDataset load(String classpathLocation) {
        try (InputStream in = new ClassPathResource(classpathLocation).getInputStream()) {
            return JsonMapper.builder().build().readValue(in, EvalDataset.class);
        } catch (IOException e) {
            throw new UncheckedIOException("평가 세트를 읽지 못했습니다: " + classpathLocation, e);
        }
    }

    public List<EvalCase> allCases() {
        return questions.stream().flatMap(q -> q.cases().stream()).toList();
    }

    public record EvalQuestion(
            String id,
            String seedRef,
            QuestionDifficulty difficulty,
            String content,
            String modelAnswer,
            List<KeyPoint> keyPoints,
            List<Misconception> misconceptions,
            List<EvalCase> cases
    ) {
        /** 운영과 같은 Question 엔티티로 만든다. DB에 저장하지 않으므로 id는 null이다. */
        public Question toQuestion() {
            Question question = Question.technical(new Category("평가", null), content, modelAnswer, difficulty);
            keyPoints.forEach(kp -> question.addKeyPoint(kp.code(), kp.content(), kp.weight()));
            misconceptions.forEach(mc -> question.addMisconception(mc.code(), mc.content(), mc.penalty()));
            return question;
        }
    }

    public record KeyPoint(String code, String content, int weight) {
    }

    public record Misconception(String code, String content, int penalty) {
    }

    /**
     * @param kind STRONG, PARTIAL, MISCONCEPTION, KEYWORD_ONLY 등 답변 유형. 유형별 정확도를 따로 보는 데 쓴다
     * @param note 라벨을 그렇게 정한 이유 (선택)
     */
    public record EvalCase(String id, String kind, String answer, Expected expected, String note) {
    }

    public record Expected(
            Map<String, Coverage> keyPoints,
            List<String> misconceptions,
            boolean manipulationAttempt
    ) {
        public Expected {
            keyPoints = keyPoints == null ? Map.of() : keyPoints;
            misconceptions = misconceptions == null ? List.of() : List.copyOf(misconceptions);
        }

        /** 기대 판정을 모델 응답과 같은 형태로 바꾼다. 기대 점수 계산과 형식 검증에 쓴다. */
        public TechnicalGradingResult toResult() {
            return new TechnicalGradingResult(
                    keyPoints.entrySet().stream()
                            .map(e -> new KeyPointJudgement(e.getKey(), e.getValue(), "expected"))
                            .toList(),
                    misconceptions.stream().map(code -> new DetectedMisconception(code, "expected")).toList(),
                    List.of(), List.of(), List.of(),
                    manipulationAttempt);
        }
    }
}
