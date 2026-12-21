package com.example.interview_backend.domain.board.repository;

import com.example.interview_backend.domain.board.dto.CommentRow;
import com.example.interview_backend.domain.board.entity.BoardComment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BoardCommentRepository extends JpaRepository<BoardComment, Long> {

    // 게시글의 댓글 목록 (작성자 닉네임을 JOIN으로 한 번에 조회, 오래된 순)
    @Query("""
        select new com.example.interview_backend.domain.board.dto.CommentRow(
            c.id, m.id, m.nickname, m.nicknameTag, c.content, c.createdAt, c.updatedAt)
        from BoardComment c
        join c.member m
        where c.board.id = :boardId
        order by c.createdAt asc
        """)
    List<CommentRow> findRows(@Param("boardId") Long boardId);

    // 게시글 삭제 전에 그 글의 댓글을 한 번에 삭제 (외래키 오류 방지)
    @Modifying
    @Query("delete from BoardComment c where c.board.id = :boardId")
    void deleteByBoardId(@Param("boardId") Long boardId);
}
