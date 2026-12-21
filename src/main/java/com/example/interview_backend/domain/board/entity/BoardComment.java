package com.example.interview_backend.domain.board.entity;


import com.example.interview_backend.common.entity.BaseTimeEntity;
import com.example.interview_backend.domain.member.entity.Member;
import jakarta.persistence.*;
import lombok.Getter;

@Entity
@Table(name = "board_comments")
@Getter
public class BoardComment extends BaseTimeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name = "board_id",nullable = false)
    private Board board;

    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name = "member_id",nullable = false)
    private Member member;

    @Column(nullable = false, length =1000)
    private String content;

    public BoardComment(){};

    public BoardComment(Board board, Member member, String content) {
        this.board = board;
        this.member = member;
        this.content = content;
    }

    public static BoardComment create(Board board, Member member, String content){
        BoardComment c=new BoardComment();
                c.board=board;
                c.member=member;
                c.content=content;

                return c;
    }

    public void update(String content){
        this.content=content;
    }
}
