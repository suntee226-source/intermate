package com.example.interview_backend.domain.mypage.service;



import com.example.interview_backend.domain.grading.ScoringProperties;
import com.example.interview_backend.domain.interview.entity.AnswerStatus;
import com.example.interview_backend.domain.interview.entity.SessionStatus;
import com.example.interview_backend.domain.mypage.dto.CategoryStatResponse;
import com.example.interview_backend.domain.mypage.dto.MySummaryResponse;
import com.example.interview_backend.domain.mypage.dto.SummaryRow;
import com.example.interview_backend.domain.mypage.dto.WeakQuestionResponse;
import com.example.interview_backend.domain.mypage.repository.MyPageRepository;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.interview_backend.domain.interview.entity.InterviewSession;
import com.example.interview_backend.domain.interview.repository.InterviewSessionRepository;
import com.example.interview_backend.domain.mypage.dto.InterviewRecordResponse;

import com.example.interview_backend.domain.interview.entity.AiFeedback;
import com.example.interview_backend.domain.interview.entity.InterviewAnswer;

import com.example.interview_backend.domain.interview.repository.AiFeedbackRepository;
import com.example.interview_backend.domain.mypage.dto.AnswerAnalysis;
import com.example.interview_backend.domain.mypage.dto.InterviewAnswerDetailResponse;
import com.example.interview_backend.domain.mypage.dto.InterviewDetailResponse;

import jakarta.persistence.EntityNotFoundException;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import java.util.Comparator;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class MyPageService {

    private static final double WEAK_RATIO = 0.6;    // 평균이 만점의 60% 미만 → 약함
    private static final double STRONG_RATIO = 0.8;  // 80% 이상 → 강함
    private static final long MIN_SAMPLES = 3;

    private final MyPageRepository myPageRepository;
    private final ScoringProperties scoring;
    private final InterviewSessionRepository interviewSessionRepository;
    private final AiFeedbackRepository aiFeedbackRepository;
    private final AnswerAnalysisFactory answerAnalysisFactory;

    public MyPageService(MyPageRepository myPageRepository, ScoringProperties scoring, InterviewSessionRepository interviewSessionRepository, AiFeedbackRepository aiFeedbackRepository, AnswerAnalysisFactory answerAnalysisFactory) {
        this.myPageRepository = myPageRepository;
        this.scoring = scoring;
        this.interviewSessionRepository = interviewSessionRepository;
        this.aiFeedbackRepository = aiFeedbackRepository;
        this.answerAnalysisFactory = answerAnalysisFactory;
    }

    // 마이페이지 상단 요약 정보
    public MySummaryResponse summary(Long memberId) {
        SummaryRow row = myPageRepository.findSummary(memberId, SessionStatus.COMPLETED);
        double avg = row.avgTotalScore() == null ? 0 : round1(row.avgTotalScore());
        return new MySummaryResponse(row.completedSessions(), avg, row.highestScore());
    }

    // 분야별 강점/약점 통계
    public List<CategoryStatResponse> categoryStats(Long memberId) {
        int max = scoring.getMaxScore();
        return myPageRepository.findCategoryStats(memberId, AnswerStatus.COMPLETED, max).stream()
                .map(r -> new CategoryStatResponse(
                        r.categoryId(), r.categoryName(), r.parentName(),
                        round1(r.avgScore()), r.answerCount(), r.perfectCount(),
                        level(r.avgScore(), r.answerCount(), max)))
                .sorted(Comparator.comparingDouble(CategoryStatResponse::avgScore)) // 약한 순
                .toList();
    }

    public List<WeakQuestionResponse> weakQuestions(Long memberId, Long categoryId, int page, int size) {
        return myPageRepository.findWeakQuestions(
                memberId, AnswerStatus.COMPLETED, scoring.getMaxScore(), categoryId,
                PageRequest.of(page, size));
    }

    private String level(double avg, long count, int max) {
        if (count < MIN_SAMPLES) return "INSUFFICIENT";
        double ratio = avg / max;
        if (ratio < WEAK_RATIO) return "WEAK";
        return ratio >= STRONG_RATIO ? "STRONG" : "NORMAL";
    }

    private double round1(double v) { return Math.round(v * 10) / 10.0; }

    // 면접 기록 목록
    public List<InterviewRecordResponse> interviewRecords(
            Long memberId,
            int page,
            int size
    ) {
        return interviewSessionRepository
                .findByMemberIdAndStatusOrderByCreatedAtDescIdDesc(
                        memberId,
                        SessionStatus.COMPLETED,
                        PageRequest.of(page, size)
                )
                .getContent()
                .stream()
                .map(session -> new InterviewRecordResponse(
                        session.getId(),
                        session.getCategory().getName(),
                        String.valueOf(session.getDifficulty()),
                        session.getTotalScore(),
                        String.valueOf(session.getCompletedAt())
                ))
                .toList();
    }

    // 면접 기록 상세 조회
    public InterviewDetailResponse interviewDetail(Long memberId, Long interviewId) {

        InterviewSession session = interviewSessionRepository
                .findWithAnswersById(interviewId)
                .orElseThrow(() -> new EntityNotFoundException("면접 기록을 찾을 수 없습니다."));

        // 다른 회원의 면접 기록은 조회할 수 없도록 검증
        if (!session.getMember().getId().equals(memberId)) {
            throw new EntityNotFoundException("면접 기록을 찾을 수 없습니다.");
        }

        List<InterviewAnswer> answers = session.getAnswers();

        // 답변 ID 목록
        List<Long> answerIds = answers.stream()
                .map(InterviewAnswer::getId)
                .toList();

        // AI 피드백 일괄 조회
        List<AiFeedback> feedbackList = answerIds.isEmpty()
                ? List.of()
                : aiFeedbackRepository.findByAnswerIdIn(answerIds);

        feedbackList.forEach(feedback -> {
            System.out.println("feedbackId = " + feedback.getId());
            System.out.println("answerId = " + feedback.getAnswer().getId());
            System.out.println("judgements = " + feedback.getJudgements());
        });

        Map<Long, AiFeedback> feedbackMap = feedbackList.stream()
                .collect(Collectors.toMap(
                        feedback -> feedback.getAnswer().getId(),
                        Function.identity()
                ));

        // 질문별 답변 및 피드백 DTO 변환
        List<InterviewAnswerDetailResponse> answerDetails = answers.stream()
                .map(answer -> {
                    AiFeedback feedback = feedbackMap.get(answer.getId());

                    return new InterviewAnswerDetailResponse(
                            answer.getId(),
                            answer.getQuestionOrder(),
                            answer.getQuestion().getId(),
                            answer.getQuestion().getContent(),
                            answer.getQuestion().getModelAnswer(),
                            answer.getAnswerText(),
                            answer.getScore(),
                            feedback != null ? feedback.getJudgements() : null,
                            feedback != null
                                    ? answerAnalysisFactory.create(feedback.getJudgements(), answer.getQuestion())
                                    : AnswerAnalysis.EMPTY,
                            feedback != null ? feedback.getStrengths() : null,
                            feedback != null ? feedback.getImprovements() : null
                    );
                })
                .toList();

        return new InterviewDetailResponse(
                session.getId(),
                session.getCategory().getName(),
                String.valueOf(session.getDifficulty()),
                session.getTotalScore(),
                session.getCompletedAt(),
                answerDetails
        );
    }


}
