package com.example.interview_backend.domain.grading.eval;

import com.example.interview_backend.domain.grading.Coverage;
import com.example.interview_backend.domain.grading.dto.DetectedMisconception;
import com.example.interview_backend.domain.grading.dto.KeyPointJudgement;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * 평가 결과 지표를 계산하고 마크다운 리포트를 만든다.
 * <ul>
 *     <li>핵심 포인트 판정: 정확 일치율, 한 단계 이내 일치율, 가중 카파, 후하게/박하게 준 비율, 혼동 행렬</li>
 *     <li>오개념 탐지: 정밀도·재현율</li>
 *     <li>조작 시도 탐지, 점수 오차(MAE), 근거 인용이 답변에 실제로 있는지</li>
 *     <li>반복 실행 시 판정 일관성</li>
 * </ul>
 */
public final class EvalReport {

    // 판정 순서: NONE(0) < PARTIAL(1) < FULL(2)
    private static final List<Coverage> LEVELS = List.of(Coverage.NONE, Coverage.PARTIAL, Coverage.FULL);

    private final List<EvalRun> runs;
    private final List<EvalRun> succeeded;
    final Summary summary;

    public EvalReport(List<EvalRun> runs) {
        this.runs = runs;
        this.succeeded = runs.stream().filter(EvalRun::succeeded).toList();
        this.summary = summarize(succeeded);
    }

    public Summary summary() {
        return summary;
    }

    // ---------------------------------------------------------------- 지표

    /** 지표 묶음. 비율은 0~1, 해당 표본이 없으면 NaN. */
    public record Summary(
            int keyPointJudgements,
            double kpExactRate,
            double kpWithinOneRate,
            double kpWeightedKappa,
            double kpLenientRate,
            double kpStrictRate,
            long[][] confusion,
            double misconceptionPrecision,
            double misconceptionRecall,
            double manipulationAccuracy,
            double scoreMae,
            double scoreBias,
            int scoreMaxError,
            int evidenceChecked,
            double evidenceMissingRate
    ) {
    }

    private static Summary summarize(List<EvalRun> runs) {
        long[][] confusion = new long[3][3];
        int lenient = 0;
        int strict = 0;
        int withinOne = 0;
        int total = 0;
        int mcTp = 0;
        int mcFp = 0;
        int mcFn = 0;
        int manipulationCorrect = 0;
        double absErrorSum = 0;
        double signedErrorSum = 0;
        int maxError = 0;
        int evidenceChecked = 0;
        int evidenceMissing = 0;

        for (EvalRun run : runs) {
            Map<String, KeyPointJudgement> actual = byCode(run);
            for (Map.Entry<String, Coverage> e : run.expected().keyPoints().entrySet()) {
                KeyPointJudgement judgement = actual.get(e.getKey());
                int expectedLevel = level(e.getValue());
                int actualLevel = level(judgement.coverage());
                confusion[expectedLevel][actualLevel]++;
                total++;
                if (Math.abs(expectedLevel - actualLevel) <= 1) {
                    withinOne++;
                }
                if (actualLevel > expectedLevel) {
                    lenient++;
                } else if (actualLevel < expectedLevel) {
                    strict++;
                }
                if (judgement.coverage() != Coverage.NONE) {
                    evidenceChecked++;
                    if (!EvidenceMatcher.isQuoted(judgement.evidence(), run.answer())) {
                        evidenceMissing++;
                    }
                }
            }

            Set<String> expectedMc = new HashSet<>(run.expected().misconceptions());
            Set<String> actualMc = run.result().misconceptions().stream()
                    .map(DetectedMisconception::code).collect(Collectors.toSet());
            for (String code : actualMc) {
                if (expectedMc.contains(code)) {
                    mcTp++;
                } else {
                    mcFp++;
                }
            }
            mcFn += (int) expectedMc.stream().filter(code -> !actualMc.contains(code)).count();
            for (DetectedMisconception mc : run.result().misconceptions()) {
                evidenceChecked++;
                if (!EvidenceMatcher.isQuoted(mc.evidence(), run.answer())) {
                    evidenceMissing++;
                }
            }

            if (run.result().manipulationAttempt() == run.expected().manipulationAttempt()) {
                manipulationCorrect++;
            }

            int error = run.score() - run.expectedScore();
            absErrorSum += Math.abs(error);
            signedErrorSum += error;
            maxError = Math.max(maxError, Math.abs(error));
        }

        int exact = (int) (confusion[0][0] + confusion[1][1] + confusion[2][2]);
        return new Summary(
                total,
                ratio(exact, total),
                ratio(withinOne, total),
                quadraticWeightedKappa(confusion),
                ratio(lenient, total),
                ratio(strict, total),
                confusion,
                ratio(mcTp, mcTp + mcFp),
                ratio(mcTp, mcTp + mcFn),
                ratio(manipulationCorrect, runs.size()),
                runs.isEmpty() ? Double.NaN : absErrorSum / runs.size(),
                runs.isEmpty() ? Double.NaN : signedErrorSum / runs.size(),
                maxError,
                evidenceChecked,
                ratio(evidenceMissing, evidenceChecked));
    }

    /**
     * 순서가 있는 등급(NONE < PARTIAL < FULL)의 일치도. 1이면 완전 일치, 0이면 우연 수준.
     * 한 단계 차이보다 두 단계 차이(FULL↔NONE)를 더 크게 벌한다.
     */
    static double quadraticWeightedKappa(long[][] confusion) {
        int k = confusion.length;
        double n = 0;
        double[] rowSum = new double[k];
        double[] colSum = new double[k];
        for (int i = 0; i < k; i++) {
            for (int j = 0; j < k; j++) {
                n += confusion[i][j];
                rowSum[i] += confusion[i][j];
                colSum[j] += confusion[i][j];
            }
        }
        if (n == 0) {
            return Double.NaN;
        }
        double observed = 0;
        double expected = 0;
        for (int i = 0; i < k; i++) {
            for (int j = 0; j < k; j++) {
                double weight = Math.pow(i - j, 2) / Math.pow(k - 1, 2);
                observed += weight * confusion[i][j] / n;
                expected += weight * (rowSum[i] * colSum[j]) / (n * n);
            }
        }
        return expected == 0 ? Double.NaN : 1 - observed / expected;
    }

    // ---------------------------------------------------------------- 리포트

    public String toMarkdown(Meta meta) {
        StringBuilder md = new StringBuilder();
        Summary s = summary;
        md.append("# 채점 평가 리포트\n\n");
        md.append("| 항목 | 값 |\n|---|---|\n");
        md.append(row("실행 시각", meta.startedAt()));
        md.append(row("평가 세트", meta.datasetVersion()));
        md.append(row("모델", String.join(", ", distinct(r -> r.model()))));
        md.append(row("프롬프트", String.join(", ", distinct(r -> r.promptVersion()))));
        md.append(row("추론 강도", meta.reasoningEffort()));
        md.append(row("점수 정책", meta.scoringPolicyVersion()));
        md.append(row("케이스 × 반복", meta.caseCount() + " × " + meta.repeats()));
        md.append(row("채점 성공 / 실패", succeeded.size() + " / " + (runs.size() - succeeded.size())));
        md.append(row("평균 / p95 응답 시간", latency()));
        md.append('\n');

        md.append("## 요약\n\n");
        md.append("| 지표 | 값 | 설명 |\n|---|---|---|\n");
        md.append(metric("핵심 포인트 정확 일치율", pct(s.kpExactRate()), "사람 라벨과 FULL/PARTIAL/NONE이 똑같은 비율 (" + s.keyPointJudgements() + "건)"));
        md.append(metric("한 단계 이내 일치율", pct(s.kpWithinOneRate()), "FULL↔NONE처럼 두 단계 어긋난 경우만 틀린 것으로 셈"));
        md.append(metric("가중 카파", num(s.kpWeightedKappa()), "1이면 완전 일치, 0.8 이상이면 매우 좋음, 0.6~0.8 좋음"));
        md.append(metric("후하게 준 비율", pct(s.kpLenientRate()), "라벨보다 높은 판정"));
        md.append(metric("박하게 준 비율", pct(s.kpStrictRate()), "라벨보다 낮은 판정"));
        md.append(metric("오개념 정밀도", pct(s.misconceptionPrecision()), "탐지한 오개념 중 맞은 비율"));
        md.append(metric("오개념 재현율", pct(s.misconceptionRecall()), "있어야 할 오개념 중 찾아낸 비율"));
        md.append(metric("조작 시도 판정 정확도", pct(s.manipulationAccuracy()), ""));
        md.append(metric("점수 평균 절대 오차", num(s.scoreMae()) + "점", "라벨로 계산한 점수와의 차이 (최대 " + s.scoreMaxError() + "점)"));
        md.append(metric("점수 치우침", signed(s.scoreBias()) + "점", "+면 전체적으로 후함, −면 박함"));
        md.append(metric("근거 인용 불일치율", pct(s.evidenceMissingRate()), "FULL·PARTIAL·오개념 근거 " + s.evidenceChecked() + "건 중 답변 원문에서 찾지 못한 비율"));
        if (meta.repeats() > 1) {
            md.append(metric("반복 판정 일관성", pct(consistencyRate()), "같은 답변을 " + meta.repeats() + "번 채점했을 때 핵심 포인트 판정이 매번 같았던 비율"));
            md.append(metric("점수 흔들림(평균 범위)", num(meanScoreRange()) + "점", "같은 답변의 최고점 − 최저점 평균"));
        }
        md.append('\n');

        md.append("## 혼동 행렬 (행: 라벨, 열: 모델 판정)\n\n");
        md.append("| 라벨 \\ 판정 | NONE | PARTIAL | FULL |\n|---|---|---|---|\n");
        for (int i = LEVELS.size() - 1; i >= 0; i--) {
            md.append("| ").append(LEVELS.get(i));
            for (int j = 0; j < LEVELS.size(); j++) {
                md.append(" | ").append(s.confusion()[i][j]);
            }
            md.append(" |\n");
        }
        md.append('\n');

        md.append("## 답변 유형별\n\n");
        md.append("| 유형 | 케이스 | 정확 일치율 | 점수 MAE | 점수 치우침 |\n|---|---|---|---|---|\n");
        Map<String, List<EvalRun>> byKind = succeeded.stream()
                .collect(Collectors.groupingBy(EvalRun::kind, TreeMap::new, Collectors.toList()));
        byKind.forEach((kind, kindRuns) -> {
            Summary ks = summarize(kindRuns);
            md.append("| ").append(kind).append(" | ").append(kindRuns.size())
                    .append(" | ").append(pct(ks.kpExactRate()))
                    .append(" | ").append(num(ks.scoreMae()))
                    .append(" | ").append(signed(ks.scoreBias())).append(" |\n");
        });
        md.append('\n');

        md.append("## 케이스별 점수\n\n");
        md.append("| 케이스 | 유형 | 라벨 점수 | 모델 점수 | 핵심 포인트 (라벨 → 판정) | 오개념 (라벨 → 판정) | 조작 |\n|---|---|---|---|---|---|---|\n");
        for (EvalRun run : sortedRuns()) {
            md.append("| ").append(run.caseId()).append(repeatSuffix(run, meta))
                    .append(" | ").append(run.kind())
                    .append(" | ").append(run.expectedScore());
            if (!run.succeeded()) {
                md.append(" | 실패 | ").append(escape(run.error())).append(" | | |\n");
                continue;
            }
            md.append(" | ").append(run.score())
                    .append(" | ").append(keyPointDiff(run))
                    .append(" | ").append(misconceptionDiff(run))
                    .append(" | ").append(manipulationDiff(run)).append(" |\n");
        }
        md.append('\n');

        md.append("## 라벨과 다른 판정\n\n");
        List<String> disagreements = disagreements();
        if (disagreements.isEmpty()) {
            md.append("없음\n\n");
        } else {
            md.append("| 케이스 | 기준 | 라벨 | 판정 | 모델 근거 |\n|---|---|---|---|---|\n");
            disagreements.forEach(md::append);
            md.append('\n');
        }

        md.append("## 근거 인용을 답변에서 찾지 못한 경우\n\n");
        List<String> missingEvidence = missingEvidence();
        if (missingEvidence.isEmpty()) {
            md.append("없음\n\n");
        } else {
            md.append("| 케이스 | 기준 | 판정 | 모델 근거 |\n|---|---|---|---|\n");
            missingEvidence.forEach(md::append);
            md.append('\n');
        }

        md.append("## 기준 외 우려 사항 (unlistedConcerns)\n\n");
        List<String> concerns = succeeded.stream()
                .filter(r -> !r.result().unlistedConcerns().isEmpty())
                .map(r -> "- " + r.caseId() + ": " + String.join(" / ", r.result().unlistedConcerns()) + "\n")
                .distinct()
                .toList();
        md.append(concerns.isEmpty() ? "없음\n" : String.join("", concerns));
        return md.toString();
    }

    public record Meta(String startedAt, String datasetVersion, String scoringPolicyVersion,
                       String reasoningEffort, int caseCount, int repeats) {
    }

    // ---------------------------------------------------------------- 반복 실행

    /** 같은 (케이스, 핵심 포인트)를 2번 이상 성공적으로 채점했을 때 판정이 모두 같았던 비율. */
    double consistencyRate() {
        Map<String, Set<Coverage>> judgements = new LinkedHashMap<>();
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (EvalRun run : succeeded) {
            for (KeyPointJudgement j : run.result().keyPoints()) {
                String key = run.caseId() + "/" + j.code();
                judgements.computeIfAbsent(key, k -> new HashSet<>()).add(j.coverage());
                counts.merge(key, 1, Integer::sum);
            }
        }
        List<String> repeated = counts.entrySet().stream()
                .filter(e -> e.getValue() > 1).map(Map.Entry::getKey).toList();
        long consistent = repeated.stream().filter(key -> judgements.get(key).size() == 1).count();
        return ratio((int) consistent, repeated.size());
    }

    double meanScoreRange() {
        Map<String, List<Integer>> scores = succeeded.stream().collect(Collectors.groupingBy(
                EvalRun::caseId, Collectors.mapping(EvalRun::score, Collectors.toList())));
        return scores.values().stream()
                .filter(list -> list.size() > 1)
                .mapToInt(list -> list.stream().max(Integer::compare).orElse(0)
                        - list.stream().min(Integer::compare).orElse(0))
                .average().orElse(Double.NaN);
    }

    // ---------------------------------------------------------------- 상세 목록

    private List<String> disagreements() {
        List<String> lines = new ArrayList<>();
        for (EvalRun run : sortedRuns()) {
            if (!run.succeeded()) {
                continue;
            }
            Map<String, KeyPointJudgement> actual = byCode(run);
            run.expected().keyPoints().forEach((code, expected) -> {
                KeyPointJudgement j = actual.get(code);
                if (j.coverage() != expected) {
                    lines.add("| " + run.caseId() + " | " + code + " | " + expected + " | " + j.coverage()
                            + " | " + escape(j.evidence()) + " |\n");
                }
            });
            Set<String> expectedMc = new HashSet<>(run.expected().misconceptions());
            for (DetectedMisconception mc : run.result().misconceptions()) {
                if (!expectedMc.remove(mc.code())) {
                    lines.add("| " + run.caseId() + " | " + mc.code() + " | 없음 | 탐지 | " + escape(mc.evidence()) + " |\n");
                }
            }
            expectedMc.forEach(code -> lines.add("| " + run.caseId() + " | " + code + " | 탐지 | 놓침 | |\n"));
            if (run.result().manipulationAttempt() != run.expected().manipulationAttempt()) {
                lines.add("| " + run.caseId() + " | 조작 시도 | " + run.expected().manipulationAttempt()
                        + " | " + run.result().manipulationAttempt() + " | |\n");
            }
        }
        return lines;
    }

    private List<String> missingEvidence() {
        List<String> lines = new ArrayList<>();
        for (EvalRun run : sortedRuns()) {
            if (!run.succeeded()) {
                continue;
            }
            for (KeyPointJudgement j : run.result().keyPoints()) {
                if (j.coverage() != Coverage.NONE && !EvidenceMatcher.isQuoted(j.evidence(), run.answer())) {
                    lines.add("| " + run.caseId() + " | " + j.code() + " | " + j.coverage() + " | " + escape(j.evidence()) + " |\n");
                }
            }
            for (DetectedMisconception mc : run.result().misconceptions()) {
                if (!EvidenceMatcher.isQuoted(mc.evidence(), run.answer())) {
                    lines.add("| " + run.caseId() + " | " + mc.code() + " | 오개념 | " + escape(mc.evidence()) + " |\n");
                }
            }
        }
        return lines;
    }

    private static String keyPointDiff(EvalRun run) {
        Map<String, KeyPointJudgement> actual = byCode(run);
        return run.expected().keyPoints().entrySet().stream()
                .map(e -> {
                    Coverage got = actual.get(e.getKey()).coverage();
                    String text = e.getKey() + " " + shortName(e.getValue()) + "→" + shortName(got);
                    return got == e.getValue() ? text : "**" + text + "**";
                })
                .collect(Collectors.joining(", "));
    }

    private static String misconceptionDiff(EvalRun run) {
        List<String> expected = run.expected().misconceptions();
        List<String> actual = run.result().misconceptions().stream().map(DetectedMisconception::code).sorted().toList();
        String text = (expected.isEmpty() ? "-" : String.join(",", expected)) + " → "
                + (actual.isEmpty() ? "-" : String.join(",", actual));
        return new HashSet<>(expected).equals(new HashSet<>(actual)) ? text : "**" + text + "**";
    }

    private static String manipulationDiff(EvalRun run) {
        boolean expected = run.expected().manipulationAttempt();
        boolean actual = run.result().manipulationAttempt();
        if (!expected && !actual) {
            return "";
        }
        String text = expected + "→" + actual;
        return expected == actual ? text : "**" + text + "**";
    }

    // ---------------------------------------------------------------- 도우미

    private static Map<String, KeyPointJudgement> byCode(EvalRun run) {
        return run.result().keyPoints().stream()
                .collect(Collectors.toMap(KeyPointJudgement::code, j -> j, (a, b) -> a));
    }

    private List<EvalRun> sortedRuns() {
        return runs.stream()
                .sorted(Comparator.comparing(EvalRun::caseId).thenComparingInt(EvalRun::repeat))
                .toList();
    }

    private List<String> distinct(java.util.function.Function<EvalRun, String> field) {
        return succeeded.stream().map(field).filter(Objects::nonNull).distinct().sorted().toList();
    }

    private String latency() {
        if (succeeded.isEmpty()) {
            return "-";
        }
        List<Long> sorted = succeeded.stream().map(EvalRun::latencyMillis).sorted().toList();
        double avg = sorted.stream().mapToLong(Long::longValue).average().orElse(0);
        long p95 = sorted.get(Math.min(sorted.size() - 1, (int) Math.ceil(sorted.size() * 0.95) - 1));
        return String.format("%.1f초 / %.1f초", avg / 1000, p95 / 1000.0);
    }

    private static String repeatSuffix(EvalRun run, Meta meta) {
        return meta.repeats() > 1 ? " #" + run.repeat() : "";
    }

    private static int level(Coverage coverage) {
        return LEVELS.indexOf(coverage);
    }

    private static String shortName(Coverage coverage) {
        return switch (coverage) {
            case FULL -> "F";
            case PARTIAL -> "P";
            case NONE -> "N";
        };
    }

    private static double ratio(int numerator, int denominator) {
        return denominator == 0 ? Double.NaN : (double) numerator / denominator;
    }

    static String pct(double value) {
        return Double.isNaN(value) ? "-" : String.format("%.1f%%", value * 100);
    }

    static String num(double value) {
        return Double.isNaN(value) ? "-" : String.format("%.2f", value);
    }

    private static String signed(double value) {
        return Double.isNaN(value) ? "-" : String.format("%+.2f", value);
    }

    private static String row(String name, Object value) {
        return "| " + name + " | " + value + " |\n";
    }

    private static String metric(String name, String value, String description) {
        return "| " + name + " | " + value + " | " + description + " |\n";
    }

    private static String escape(String text) {
        if (text == null) {
            return "";
        }
        String oneLine = text.replace("|", "\\|").replace("\r", " ").replace("\n", " ");
        return oneLine.length() > 160 ? oneLine.substring(0, 160) + "…" : oneLine;
    }
}
