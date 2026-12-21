package com.example.interview_backend.domain.mypage.dto;

public record CategoryStatRow(Long categoryId, String categoryName, String parentName,
                              Double avgScore, Long answerCount, Long perfectCount)
{

}
