package com.example.interview_backend.domain.board.repository;

import com.example.interview_backend.domain.board.entity.Board;
import com.example.interview_backend.domain.board.entity.BoardType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface BoardRepository extends JpaRepository<Board,Long> {
    Page<Board> findByBoardType(BoardType boardType, Pageable pageable);
    Page<Board> findByBoardTypeAndTitleContaining(BoardType boardType, String keyword, Pageable pageable);
}
