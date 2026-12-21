package com.example.interview_backend.common.util;

/**
 * 부분 일치 검색용 LIKE 패턴. 사용자가 입력한 %, _ 가 와일드카드로 해석되지 않도록 '!' 로 이스케이프한다.
 * 쿼리에서는 반드시 {@code like :pattern escape '!'} 로 써야 한다.
 */
public final class LikePatterns {

    public static final char ESCAPE = '!';

    private LikePatterns() {
    }

    /** 부분 일치 패턴. 비어 있으면 null (조건 없음) */
    public static String contains(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }
        return "%" + escape(keyword.strip()) + "%";
    }

    public static String escape(String value) {
        StringBuilder sb = new StringBuilder(value.length());
        for (char c : value.toCharArray()) {
            if (c == ESCAPE || c == '%' || c == '_') {
                sb.append(ESCAPE);
            }
            sb.append(c);
        }
        return sb.toString();
    }
}
