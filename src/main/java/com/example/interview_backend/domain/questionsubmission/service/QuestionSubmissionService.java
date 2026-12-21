package com.example.interview_backend.domain.questionsubmission.service;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.domain.board.dto.PageResponse;
import com.example.interview_backend.domain.category.Category;
import com.example.interview_backend.domain.category.repository.CategoryRepository;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.member.repository.MemberRepository;
import com.example.interview_backend.domain.questionsubmission.dto.MyQuestionSubmissionResponse;
import com.example.interview_backend.domain.questionsubmission.dto.QuestionSubmissionCreateRequest;
import com.example.interview_backend.domain.questionsubmission.entity.QuestionSubmission;
import com.example.interview_backend.domain.questionsubmission.repository.QuestionSubmissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 사용자 쪽 질문 건의: 제출·내 목록·취소 (#79) */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class QuestionSubmissionService {

    private final QuestionSubmissionRepository submissionRepository;
    private final MemberRepository memberRepository;
    private final CategoryRepository categoryRepository;

    @Transactional
    public MyQuestionSubmissionResponse submit(Long memberId, QuestionSubmissionCreateRequest request) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new BusinessException(ErrorCode.CATEGORY_NOT_FOUND));

        QuestionSubmission submission = QuestionSubmission.create(member, category, request.difficulty(),
                request.content().strip(), blankToNull(request.modelAnswer()));
        return MyQuestionSubmissionResponse.from(submissionRepository.save(submission));
    }

    public PageResponse<MyQuestionSubmissionResponse> mySubmissions(Long memberId, int page, int size) {
        return PageResponse.from(submissionRepository
                .findByMemberIdOrderByCreatedAtDescIdDesc(memberId, PageRequest.of(page, size))
                .map(MyQuestionSubmissionResponse::from));
    }

    @Transactional
    public void cancel(Long memberId, Long submissionId) {
        QuestionSubmission submission = submissionRepository.findByIdForUpdate(submissionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.QUESTION_SUBMISSION_NOT_FOUND));
        submission.cancel(memberId);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
