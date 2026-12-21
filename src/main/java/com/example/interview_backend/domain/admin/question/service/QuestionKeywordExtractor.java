package com.example.interview_backend.domain.admin.question.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 유사 질문 검색용 키워드 추출 (#79).
 * 형태소 분석기 없이 조사·어미를 떼고, 면접 질문에 흔히 붙는 말(무엇인가요, 설명해주세요, 차이 등)을 버린다.
 * 떼어 낸 결과는 LIKE '%키워드%' 로 쓰이므로, 조금 덜 떼거나 더 떼더라도 부분 일치로 대부분 보정된다.
 */
public final class QuestionKeywordExtractor {

    public static final int MAX_KEYWORDS = 10;
    private static final int MIN_LENGTH = 2;

    // 길이가 긴 것부터 확인한다. 떼고 남은 말이 MIN_LENGTH 이상일 때만 뗀다
    private static final List<String> SUFFIXES = List.of(
            "하는지", "되는지", "에서는", "으로는", "이라는", "이라면", "에서의", "시키는",
            "이란", "라는", "에서", "으로", "에게", "까지", "부터", "보다", "처럼", "이나", "에는", "에도",
            "와의", "과의", "이며", "하는", "되는", "하며", "하고", "해야", "하여", "하면", "되어", "되면",
            "란", "은", "는", "이", "가", "을", "를", "의", "에", "와", "과", "로", "나", "도", "만",
            "할", "한", "된", "될");

    // 이렇게 끝나는 말은 서술어로 보고 버린다 (무엇인가요, 있을까, 합니다, 동작하는지 등)
    private static final List<String> PREDICATE_ENDINGS = List.of("요", "까", "니다", "인지", "는지", "은지");

    private static final Set<String> STOPWORDS = Set.of(
            // 질문 형식
            "무엇", "무엇인", "무엇이", "뭔가", "설명", "설명해", "어떻게", "어떤", "어떠한", "어느", "무슨", "왜",
            "대해", "대해서", "대하여", "관해", "관하여", "말해", "알려", "주세요", "해주세요",
            // 어떤 주제에나 붙는 말
            "차이", "차이점", "비교", "경우", "방법", "이유", "장단점", "장점", "단점", "사용", "정의", "개념",
            "예시", "의미", "역할", "특징", "종류", "동작", "원리", "상황", "주의", "주의점", "실무", "각각",
            "그리고", "또는", "그것", "이것", "하나", "있는", "없는", "있다", "없다", "같은", "다른", "위해",
            "통해", "따라", "때문", "어디", "언제", "가지",
            // 상황형 질문마다 붙는 말 (원인과 해결 방법, 문제가 발생 등). 이것만 겹쳐도 유사도가 30~40%로 올라간다
            "원인", "해결", "해결책", "방안", "대안", "문제", "발생", "현상", "과정", "전략", "설계",
            // 영어
            "the", "an", "is", "are", "of", "to", "in", "on", "and", "or", "for", "what", "how", "why",
            "with", "vs", "between", "difference");

    private QuestionKeywordExtractor() {
    }

    /** 키워드를 문장에 나온 순서로, 중복 없이 최대 {@link #MAX_KEYWORDS}개 돌려준다. 길이가 긴 말을 우선 남긴다 */
    public static List<String> extract(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        Set<String> keywords = new LinkedHashSet<>();
        for (String token : normalize(text).split("\\s+")) {
            String keyword = toKeyword(token);
            if (keyword != null) {
                keywords.add(keyword);
            }
        }
        if (keywords.size() <= MAX_KEYWORDS) {
            return List.copyOf(keywords);
        }
        List<String> ordered = new ArrayList<>(keywords);
        Set<String> longest = new LinkedHashSet<>(ordered.stream()
                .sorted(Comparator.comparingInt(String::length).reversed())
                .limit(MAX_KEYWORDS)
                .toList());
        return ordered.stream().filter(longest::contains).toList();
    }

    /** 소문자로 바꾸고 글자·숫자와 +, # (C++, C# 등) 외의 문자는 공백으로 바꾼다 */
    public static String normalize(String text) {
        StringBuilder sb = new StringBuilder(text.length());
        for (char c : text.toLowerCase(Locale.ROOT).toCharArray()) {
            sb.append(Character.isLetterOrDigit(c) || c == '+' || c == '#' ? c : ' ');
        }
        return sb.toString().strip();
    }

    private static String toKeyword(String token) {
        if (token.isEmpty() || endsWithAny(token, PREDICATE_ENDINGS)) {
            return null;
        }
        String stem = stripSuffix(token);
        if (stem.length() < MIN_LENGTH || STOPWORDS.contains(stem) || STOPWORDS.contains(token)) {
            return null;
        }
        return stem;
    }

    private static String stripSuffix(String token) {
        if (!isHangul(token.charAt(token.length() - 1))) {
            return token;
        }
        for (String suffix : SUFFIXES) {
            if (token.endsWith(suffix) && token.length() - suffix.length() >= MIN_LENGTH) {
                return token.substring(0, token.length() - suffix.length());
            }
        }
        return token;
    }

    private static boolean endsWithAny(String token, List<String> endings) {
        return endings.stream().anyMatch(token::endsWith);
    }

    private static boolean isHangul(char c) {
        return c >= '가' && c <= '힣';
    }
}
