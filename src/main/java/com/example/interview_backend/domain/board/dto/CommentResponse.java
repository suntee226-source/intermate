package com.example.interview_backend.domain.board.dto;

import java.time.Instant;

public record CommentResponse (
        Long id,
        String authorName,
        String authorNicknameTag,
        String content,
        boolean mine,
        Instant createdAt,
        Instant updatedAt
){
}
