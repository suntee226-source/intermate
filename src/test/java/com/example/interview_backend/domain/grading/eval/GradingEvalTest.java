package com.example.interview_backend.domain.grading.eval;

import com.example.interview_backend.common.ai.AiChatService;
import com.example.interview_backend.config.AiConfig;
import com.example.interview_backend.domain.grading.ScoreCalculator;
import com.example.interview_backend.domain.grading.ScoringProperties;
import com.example.interview_backend.domain.grading.TechnicalGrader;
import com.example.interview_backend.domain.grading.TechnicalGradingValidator;
import com.example.interview_backend.domain.grading.dto.TechnicalGrading;
import com.example.interview_backend.domain.grading.prompt.TechnicalGradingPromptBuilder;
import com.example.interview_backend.domain.question.Question;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.ai.model.chat.client.autoconfigure.ChatClientAutoConfiguration;
import org.springframework.ai.model.openai.autoconfigure.OpenAiChatAutoConfiguration;
import org.springframework.ai.model.tool.autoconfigure.ToolCallingAutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * 평가 세트를 실제 OpenAI API로 채점해 사람 라벨과 비교한다. <b>호출 비용이 든다.</b>
 * <p>
 * 일반 테스트(./gradlew test)에서는 빠지고, 아래처럼 따로 실행한다.
 * <pre>
 * ./gradlew gradingEval                       # 전체 1회
 * ./gradlew gradingEval -Peval.repeats=3      # 같은 답변을 3번씩 채점해 일관성까지 측정
 * ./gradlew gradingEval -Peval.filter=Q04     # 케이스 id가 Q04로 시작하는 것만
 * </pre>
 * 운영과 같은 application.yaml(모델·타임아웃·재시도)과 같은 TechnicalGrader·ScoreCalculator를 쓴다.
 * 결과는 build/reports/grading-eval/ 에 마크다운 리포트와 원본 JSON으로 남는다.
 */
@Tag("grading-eval")
class GradingEvalTest {

    private static final String DEFAULT_DATASET = "grading-eval/technical-dataset-v1.json";

    @Test
    void 평가_세트로_채점_품질을_측정한다() {
        assumeTrue(hasApiKey(), "OPENAI_API_KEY가 없어 채점 평가를 건너뜁니다");

        EvalDataset dataset = EvalDataset.load(System.getProperty("eval.dataset", DEFAULT_DATASET));
        int repeats = Integer.getInteger("eval.repeats", 1);
        int concurrency = Integer.getInteger("eval.concurrency", 4);
        String filter = System.getProperty("eval.filter", "");

        new ApplicationContextRunner()
                .withInitializer(new ConfigDataApplicationContextInitializer())
                .withConfiguration(AutoConfigurations.of(
                        ToolCallingAutoConfiguration.class,
                        OpenAiChatAutoConfiguration.class,
                        ChatClientAutoConfiguration.class))
                .withUserConfiguration(AiConfig.class, AiChatService.class)
                .run(context -> {
                    Environment env = context.getEnvironment();
                    ScoringProperties scoring = Binder.get(env)
                            .bind("grading.scoring", ScoringProperties.class).get();
                    ScoreCalculator scoreCalculator = new ScoreCalculator(scoring);
                    TechnicalGrader grader = new TechnicalGrader(
                            context.getBean(AiChatService.class),
                            TechnicalGradingPromptBuilder.fromClasspath(),
                            new TechnicalGradingValidator(),
                            env.getProperty("spring.ai.openai.chat.model", "unknown"));

                    String startedAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                    List<EvalRun> runs = gradeAll(dataset, filter, repeats, concurrency, grader, scoreCalculator);
                    assertThat(runs).as("eval.filter=" + filter + " 에 맞는 케이스가 없습니다").isNotEmpty();

                    EvalReport report = new EvalReport(runs);
                    int caseCount = (int) runs.stream().map(EvalRun::caseId).distinct().count();
                    String effort = env.getProperty("grading.ai.reasoning-effort", "");
                    effort = StringUtils.hasText(effort) ? effort : "모델 기본값";
                    String markdown = report.toMarkdown(new EvalReport.Meta(
                            startedAt, dataset.version(), scoring.getPolicyVersion(), effort, caseCount, repeats));
                    Path reportFile = write(runs, markdown, effort);

                    EvalReport.Summary s = report.summary();
                    System.out.printf("%n[채점 평가] KP 정확 일치 %s, 한 단계 이내 %s, 가중 카파 %s, 점수 MAE %s점, 근거 불일치 %s%n",
                            EvalReport.pct(s.kpExactRate()), EvalReport.pct(s.kpWithinOneRate()),
                            EvalReport.num(s.kpWeightedKappa()), EvalReport.num(s.scoreMae()),
                            EvalReport.pct(s.evidenceMissingRate()));
                    System.out.println("[채점 평가] 리포트: " + reportFile.toAbsolutePath());

                    assertThat(runs.stream().anyMatch(EvalRun::succeeded))
                            .as("모든 채점이 실패했습니다. 리포트의 실패 사유를 확인하세요").isTrue();
                    String minExact = System.getProperty("eval.minKpExact");
                    if (StringUtils.hasText(minExact)) {
                        assertThat(s.kpExactRate()).as("핵심 포인트 정확 일치율").isGreaterThanOrEqualTo(Double.parseDouble(minExact));
                    }
                });
    }

    private static List<EvalRun> gradeAll(EvalDataset dataset, String filter, int repeats, int concurrency,
                                          TechnicalGrader grader, ScoreCalculator scoreCalculator) throws Exception {
        Map<String, Question> questions = dataset.questions().stream()
                .collect(Collectors.toMap(EvalDataset.EvalQuestion::id, EvalDataset.EvalQuestion::toQuestion));

        List<Future<EvalRun>> futures = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(concurrency)) {
            for (EvalDataset.EvalQuestion q : dataset.questions()) {
                Question question = questions.get(q.id());
                for (EvalDataset.EvalCase c : q.cases()) {
                    if (!c.id().startsWith(filter)) {
                        continue;
                    }
                    int expectedScore = scoreCalculator.calculate(c.expected().toResult(), question.getCriteria());
                    for (int repeat = 1; repeat <= repeats; repeat++) {
                        int r = repeat;
                        futures.add(executor.submit(() ->
                                gradeOne(q.id(), c, r, expectedScore, question, grader, scoreCalculator)));
                    }
                }
            }
        }
        List<EvalRun> runs = new ArrayList<>();
        for (Future<EvalRun> future : futures) {
            runs.add(future.get());
        }
        return runs;
    }

    private static EvalRun gradeOne(String questionId, EvalDataset.EvalCase c, int repeat, int expectedScore,
                                    Question question, TechnicalGrader grader, ScoreCalculator scoreCalculator) {
        long start = System.currentTimeMillis();
        try {
            TechnicalGrading grading = grader.grade(question, c.answer());
            int score = scoreCalculator.calculate(grading.result(), question.getCriteria());
            return new EvalRun(questionId, c.id(), c.kind(), repeat, c.answer(), c.expected(), expectedScore,
                    grading.result(), score, grading.promptVersion(), grading.model(),
                    System.currentTimeMillis() - start, null);
        } catch (RuntimeException e) {
            return new EvalRun(questionId, c.id(), c.kind(), repeat, c.answer(), c.expected(), expectedScore,
                    null, null, null, null, System.currentTimeMillis() - start,
                    e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    private static Path write(List<EvalRun> runs, String markdown, String effort) throws IOException {
        Path dir = Path.of(System.getProperty("eval.outputDir", "build/reports/grading-eval"));
        Files.createDirectories(dir);
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        String model = runs.stream().map(EvalRun::model).filter(StringUtils::hasText).findFirst().orElse("unknown");
        String prompt = runs.stream().map(EvalRun::promptVersion).filter(StringUtils::hasText).findFirst().orElse("unknown");
        String base = stamp + "_" + prompt + "_" + model.replaceAll("[^A-Za-z0-9._-]", "_")
                + "_" + (effort.matches("[a-z]+") ? effort : "default");

        Path reportFile = dir.resolve(base + ".md");
        Files.writeString(reportFile, markdown, StandardCharsets.UTF_8);
        JsonMapper mapper = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();
        Files.writeString(dir.resolve(base + ".json"), mapper.writeValueAsString(runs), StandardCharsets.UTF_8);
        return reportFile;
    }

    private static boolean hasApiKey() {
        Function<String, String> lookup = key -> System.getProperty(key, System.getenv(key));
        String key = lookup.apply("OPENAI_API_KEY");
        return StringUtils.hasText(key) && !"not-configured".equals(key);
    }
}
