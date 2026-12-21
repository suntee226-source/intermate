package com.example.interview_backend.domain.board.dto;

import java.time.Instant;

public record CommentRow(
        Long id,
        Long authorId,
        String authorName,
        String authorNicknameTag,
        String content,
        Instant createdAt,
        Instant updatedAt
) {
}
