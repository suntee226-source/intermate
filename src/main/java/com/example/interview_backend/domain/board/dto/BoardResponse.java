package com.example.interview_backend.domain.board.dto;

import com.example.interview_backend.domain.board.entity.Board;
import com.example.interview_backend.domain.board.entity.BoardType;

import java.time.LocalDateTime;

public record BoardResponse (
        Long id,
        BoardType boardType,
        String title,
        String content,
        String nickName,
        String nicknameTag,
        int viewCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static BoardResponse from(Board board){
        return new BoardResponse(
                board.getId(),
                board.getBoardType(),
                board.getTitle(),
                board.getContent(),
                board.getMember().getNickname(),
                board.getMember().getNicknameTag(),
                board.getViewCount(),
                board.getCreatedAt(),
                board.getUpdatedAt()
        );
    }
}
