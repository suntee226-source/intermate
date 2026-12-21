package com.example.interview_backend.domain.board.service;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;


import com.example.interview_backend.domain.board.dto.BoardCreateRequest;
import com.example.interview_backend.domain.board.dto.BoardListResponse;
import com.example.interview_backend.domain.board.dto.BoardResponse;
import com.example.interview_backend.domain.board.dto.BoardUpdateRequest;
import com.example.interview_backend.domain.board.dto.PageResponse;
import com.example.interview_backend.domain.board.entity.Board;
import com.example.interview_backend.domain.board.entity.BoardType;
import com.example.interview_backend.domain.board.repository.BoardCommentRepository;
import com.example.interview_backend.domain.board.repository.BoardRepository;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.member.repository.MemberRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class BoardService {
    private final BoardRepository boardRepository;
    private final MemberRepository memberRepository;
    private final BoardCommentRepository boardCommentRepository;

    public BoardService(BoardRepository boardRepository, MemberRepository memberRepository,
                        BoardCommentRepository boardCommentRepository) {
        this.boardRepository = boardRepository;
        this.memberRepository = memberRepository;
        this.boardCommentRepository = boardCommentRepository;
    }

    // 글 작성
    @Transactional
    public BoardResponse create(Long memberId, BoardCreateRequest request){
        Member member=memberRepository.findById(memberId)
                .orElseThrow(
                        ()-> new BusinessException(ErrorCode.MEMBER_NOT_FOUND)
                );

        Board board=new Board(member,request.boardType(),request.title(),request.content());
        return BoardResponse.from(boardRepository.save(board));
    }

    // 글 상세 조회
    @Transactional
    public BoardResponse getDetail(Long id){
        Board board=findBoard(id);
        board.increaseViewCount();
        return BoardResponse.from(board);
    }

    // 글 삭제
    @Transactional
    public void delete(Long id, Long memberId){
        Board board=findBoard(id);
        validWriter(board,memberId);
        boardCommentRepository.deleteByBoardId(id);   // 댓글이 남아 있으면 외래키 오류가 나므로 먼저 삭제
        boardRepository.delete(board);
    }

    // 글 수정
    @Transactional
    public BoardResponse update(Long id, Long memberId, BoardUpdateRequest request){
        Board board=findBoard(id);
        validWriter(board,memberId);
        board.update(request.title(),request.content());
        return BoardResponse.from(board);
    }

    // 글 목록(게시판 종류별, 최신순)
    public PageResponse<BoardListResponse> getList(BoardType boardType, String keyword, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());

        Page<Board> result=(keyword==null || keyword.isBlank())
                ? boardRepository.findByBoardType(boardType,pageable)
                : boardRepository.findByBoardTypeAndTitleContaining(boardType,keyword.trim(),pageable);

        return PageResponse.from(result.map(BoardListResponse::from));
    }





    private Board findBoard(Long id){
        return boardRepository.findById(id)
                .orElseThrow(
                        ()-> new BusinessException(ErrorCode.BOARD_NOT_FOUND)
                );
    }

    private void validWriter(Board board, Long memberId){
        if(!board.getMember().getId().equals(memberId)){
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }
    }
}
