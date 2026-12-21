package com.example.interview_backend.domain.admin.question.service;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.domain.admin.question.dto.AdminQuestionSubmissionResponse;
import com.example.interview_backend.domain.admin.question.dto.QuestionSubmissionApproveRequest;
import com.example.interview_backend.domain.admin.question.dto.QuestionSubmissionApproveRequest.KeyPoint;
import com.example.interview_backend.domain.admin.question.dto.QuestionSubmissionApproveRequest.Misconception;
import com.example.interview_backend.domain.admin.question.dto.QuestionSubmissionRejectRequest;
import com.example.interview_backend.domain.admin.question.dto.SimilarQuestionSearchResponse;
import com.example.interview_backend.domain.board.dto.PageResponse;
import com.example.interview_backend.domain.category.Category;
import com.example.interview_backend.domain.category.repository.CategoryRepository;
import com.example.interview_backend.domain.grading.ScoringProperties;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.member.repository.MemberRepository;
import com.example.interview_backend.domain.question.Question;
import com.example.interview_backend.domain.question.repository.QuestionRepository;
import com.example.interview_backend.domain.questionsubmission.entity.QuestionSubmission;
import com.example.interview_backend.domain.questionsubmission.entity.QuestionSubmissionStatus;
import com.example.interview_backend.domain.questionsubmission.repository.QuestionSubmissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/** 관리자 질문 건의 검토: 목록·상세·유사 질문·승인·반려 (#79) */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminQuestionSubmissionService {

    private final QuestionSubmissionRepository submissionRepository;
    private final QuestionRepository questionRepository;
    private final CategoryRepository categoryRepository;
    private final MemberRepository memberRepository;
    private final SimilarQuestionService similarQuestionService;
    private final ScoringProperties scoringProperties;

    public PageResponse<AdminQuestionSubmissionResponse> list(QuestionSubmissionStatus status, int page, int size) {
        return PageResponse.from(submissionRepository.findForAdmin(status, PageRequest.of(page, size))
                .map(AdminQuestionSubmissionResponse::from));
    }

    public AdminQuestionSubmissionResponse detail(Long submissionId) {
        return AdminQuestionSubmissionResponse.from(submissionRepository.findDetailById(submissionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.QUESTION_SUBMISSION_NOT_FOUND)));
    }

    public SimilarQuestionSearchResponse similarQuestions(Long submissionId, Integer limit) {
        QuestionSubmission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.QUESTION_SUBMISSION_NOT_FOUND));
        return similarQuestionService.search(submission.getContent(), limit);
    }

    /**
     * 건의를 승인하고 요청 내용으로 질문과 채점 기준을 만든다. 건의 행을 잠가 두 관리자가 동시에 처리해도 한 번만 반영된다.
     * 질문은 activate=false 면 비활성으로 저장되어 출제되지 않는다.
     */
    @Transactional
    public AdminQuestionSubmissionResponse approve(Long adminId, Long submissionId,
                                                   QuestionSubmissionApproveRequest request) {
        QuestionSubmission submission = lockPending(submissionId);
        validateCriteria(request);
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new BusinessException(ErrorCode.CATEGORY_NOT_FOUND));
        Member reviewer = findMember(adminId);

        Question question = Question.technical(category, request.content().strip(),
                blankToNull(request.modelAnswer()), request.difficulty());
        List<KeyPoint> keyPoints = request.keyPoints();
        for (int i = 0; i < keyPoints.size(); i++) {
            question.addKeyPoint("KP" + (i + 1), keyPoints.get(i).content().strip(), keyPoints.get(i).weight());
        }
        List<Misconception> misconceptions = request.misconceptionsOrEmpty();
        for (int i = 0; i < misconceptions.size(); i++) {
            question.addMisconception("MC" + (i + 1), misconceptions.get(i).content().strip(),
                    misconceptions.get(i).penalty());
        }
        if (request.activate()) {
            question.activate();
        }
        questionRepository.save(question);

        submission.approve(reviewer, question, blankToNull(request.reviewComment()), Instant.now());
        return AdminQuestionSubmissionResponse.from(submission);
    }

    @Transactional
    public AdminQuestionSubmissionResponse reject(Long adminId, Long submissionId,
                                                  QuestionSubmissionRejectRequest request) {
        QuestionSubmission submission = lockPending(submissionId);
        submission.reject(findMember(adminId), request.reason().strip(), Instant.now());
        return AdminQuestionSubmissionResponse.from(submission);
    }

    private QuestionSubmission lockPending(Long submissionId) {
        QuestionSubmission submission = submissionRepository.findByIdForUpdate(submissionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.QUESTION_SUBMISSION_NOT_FOUND));
        if (!submission.isPending()) {
            throw new BusinessException(ErrorCode.QUESTION_SUBMISSION_ALREADY_REVIEWED);
        }
        return submission;
    }

    // 채점(ScoreCalculator)과 같은 조건: 핵심 포인트 weight 합이 만점이어야 한다
    private void validateCriteria(QuestionSubmissionApproveRequest request) {
        int totalWeight = request.keyPoints().stream().mapToInt(KeyPoint::weight).sum();
        if (totalWeight != scoringProperties.getMaxScore()) {
            throw new BusinessException("핵심 포인트 weight 합은 " + scoringProperties.getMaxScore()
                    + "이어야 합니다. 현재: " + totalWeight, ErrorCode.INVALID_QUESTION_CRITERIA);
        }
    }

    private Member findMember(Long memberId) {
        return memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
