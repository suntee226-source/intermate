package com.example.interview_backend.domain.grading.eval;

import java.util.Arrays;
import java.util.regex.Pattern;

/**
 * 모델이 근거로 인용한 문장이 지원자 답변에 실제로 있는지 확인한다.
 * 공백·문장부호·따옴표 차이는 무시하고, "..." 로 줄인 인용은 조각마다 확인한다.
 */
final class EvidenceMatcher {

    private static final Pattern ELLIPSIS = Pattern.compile("\\.{2,}|…");
    // 글자·숫자만 남긴다 (한글·영문·숫자 모두 포함)
    private static final Pattern NON_TEXT = Pattern.compile("[^\\p{L}\\p{N}]");
    // 이보다 짧은 조각은 우연히 일치할 수 있어 판단에서 뺀다
    private static final int MIN_FRAGMENT_LENGTH = 4;

    private EvidenceMatcher() {
    }

    static boolean isQuoted(String evidence, String answer) {
        if (evidence == null || evidence.isBlank()) {
            return false;
        }
        String normalizedAnswer = normalize(answer);
        String[] fragments = Arrays.stream(ELLIPSIS.split(evidence))
                .map(EvidenceMatcher::normalize)
                .filter(f -> f.length() >= MIN_FRAGMENT_LENGTH)
                .toArray(String[]::new);
        if (fragments.length == 0) {
            return false;
        }
        return Arrays.stream(fragments).allMatch(normalizedAnswer::contains);
    }

    private static String normalize(String text) {
        return text == null ? "" : NON_TEXT.matcher(text).replaceAll("").toLowerCase();
    }
}
