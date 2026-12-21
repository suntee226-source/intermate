package com.example.interview_backend.domain.board.dto;

import com.example.interview_backend.domain.board.entity.Board;
import com.example.interview_backend.domain.board.entity.BoardType;

import java.time.LocalDateTime;

public record BoardListResponse(
        Long id,
        BoardType boardType,
        String title,
        String nickName,
        String nicknameTag,
        int viewCount,
        LocalDateTime createdAt
) {
    public static BoardListResponse from(Board board){
        return new BoardListResponse(
                board.getId(),
                board.getBoardType(),
                board.getTitle(),
                board.getMember().getNickname(),
                board.getMember().getNicknameTag(),
                board.getViewCount(),
                board.getCreatedAt()
        );

    }
}
