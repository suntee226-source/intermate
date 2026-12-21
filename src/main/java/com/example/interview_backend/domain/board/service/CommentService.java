package com.example.interview_backend.domain.board.service;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.domain.board.dto.CommentRequest;
import com.example.interview_backend.domain.board.dto.CommentResponse;
import com.example.interview_backend.domain.board.entity.Board;
import com.example.interview_backend.domain.board.entity.BoardComment;
import com.example.interview_backend.domain.board.repository.BoardCommentRepository;
import com.example.interview_backend.domain.board.repository.BoardRepository;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.member.repository.MemberRepository;
import com.example.interview_backend.security.AuthMember;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CommentService {
    private final BoardRepository boardRepository;
    private final BoardCommentRepository boardCommentRepository;
    private final MemberRepository memberRepository;

    public CommentService(BoardRepository boardRepository, BoardCommentRepository boardCommentRepository, MemberRepository memberRepository) {
        this.boardRepository = boardRepository;
        this.boardCommentRepository = boardCommentRepository;
        this.memberRepository = memberRepository;
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> list(Long boardId, AuthMember me) {
        Long meId = me == null ? null : me.memberId();   // 비로그인 조회 허용
        return boardCommentRepository.findRows(boardId).stream()
                .map(r -> new CommentResponse(r.id(), r.authorName(), r.authorNicknameTag(), r.content(),
                        r.authorId().equals(meId), r.createdAt(), r.updatedAt()))
                .toList();
    }

    @Transactional
    public CommentResponse create(Long boardId, AuthMember me, CommentRequest request){
        Board board=boardRepository.findById(boardId)
                .orElseThrow(()-> new BusinessException(ErrorCode.BOARD_NOT_FOUND));

        Member member=memberRepository.findById(me.memberId())
                .orElseThrow(()-> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
        BoardComment boardComment=boardCommentRepository.save(BoardComment.create(board,member, request.content()));

        return new CommentResponse(boardComment.getId(), member.getNickname(), member.getNicknameTag(), boardComment.getContent(),true,boardComment.getCreatedAt(), boardComment.getUpdatedAt());
    }

    @Transactional
    public void update(Long commentId, AuthMember me, CommentRequest request){
        findOwned(commentId,me).update(request.content());
    }
    @Transactional
    public void delete(Long commentId, AuthMember me){
        boardCommentRepository.delete(findOwned(commentId, me));
    }

    private BoardComment findOwned(Long commentId, AuthMember me){
        BoardComment c=boardCommentRepository.findById(commentId)
                .orElseThrow(()-> new BusinessException(ErrorCode.COMMENT_NOT_FOUND));
        if(!c.getMember().getId().equals(me.memberId())){
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }
        return c;
    }

}
