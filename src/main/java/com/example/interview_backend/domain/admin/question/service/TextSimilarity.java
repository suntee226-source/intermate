package com.example.interview_backend.domain.admin.question.service;

import java.util.HashMap;
import java.util.Map;

/**
 * 문자 bigram 기반 Dice 유사도 (#79). 띄어쓰기·문장부호·대소문자 차이는 무시한다.
 * 한국어는 조사가 붙어도 앞 글자 쌍이 겹치므로 형태소 분석 없이도 표현만 조금 다른 질문을 잡아낸다.
 */
public final class TextSimilarity {

    private TextSimilarity() {
    }

    /** 0.0(전혀 다름) ~ 1.0(같음) */
    public static double dice(String a, String b) {
        String x = compact(a);
        String y = compact(b);
        if (x.isEmpty() || y.isEmpty()) {
            return 0.0;
        }
        if (x.length() < 2 || y.length() < 2) {
            return x.equals(y) ? 1.0 : 0.0;
        }
        Map<String, Integer> bigrams = bigrams(x);
        int intersection = 0;
        for (int i = 0; i < y.length() - 1; i++) {
            String bigram = y.substring(i, i + 2);
            Integer remaining = bigrams.get(bigram);
            if (remaining != null && remaining > 0) {
                bigrams.put(bigram, remaining - 1);
                intersection++;
            }
        }
        return 2.0 * intersection / ((x.length() - 1) + (y.length() - 1));
    }

    private static String compact(String text) {
        return text == null ? "" : QuestionKeywordExtractor.normalize(text).replaceAll("\\s+", "");
    }

    private static Map<String, Integer> bigrams(String text) {
        Map<String, Integer> counts = new HashMap<>();
        for (int i = 0; i < text.length() - 1; i++) {
            counts.merge(text.substring(i, i + 2), 1, Integer::sum);
        }
        return counts;
    }
}
