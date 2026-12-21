package com.example.interview_backend.domain.interview.dto;

import java.util.Arrays;
import java.util.List;

/**
 * AiFeedback에 줄바꿈으로 이어 저장한 잘한 점·보완할 점을 목록으로 나눈다.
 */
final class FeedbackLines {

    private FeedbackLines() {
    }

    static List<String> split(String text) {
        if (text == null) {
            return List.of();
        }
        return Arrays.stream(text.split("\n"))
                .map(String::strip)
                .filter(line -> !line.isEmpty())
                .toList();
    }
}
