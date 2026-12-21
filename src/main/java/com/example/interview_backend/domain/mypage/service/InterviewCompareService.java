package com.example.interview_backend.domain.mypage.service;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.domain.interview.entity.AiFeedback;
import com.example.interview_backend.domain.interview.entity.InterviewAnswer;
import com.example.interview_backend.domain.interview.entity.InterviewSession;
import com.example.interview_backend.domain.interview.entity.SessionStatus;
import com.example.interview_backend.domain.interview.repository.AiFeedbackRepository;
import com.example.interview_backend.domain.interview.repository.InterviewSessionRepository;
import com.example.interview_backend.domain.mypage.dto.InterviewCompareResponse;
import com.example.interview_backend.domain.mypage.dto.InterviewCompareResponse.AnswerSnapshot;
import com.example.interview_backend.domain.mypage.dto.InterviewCompareResponse.InterviewSummary;
import com.example.interview_backend.domain.mypage.dto.InterviewCompareResponse.QuestionComparison;
import com.example.interview_backend.domain.mypage.dto.InterviewRecordResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 마이페이지 면접 기록 비교. 채점까지 끝난(COMPLETED) 내 면접 중 같은 카테고리끼리만 비교한다.
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class InterviewCompareService {

    private final InterviewSessionRepository sessionRepository;
    private final AiFeedbackRepository feedbackRepository;

    /**
     * 기준 면접과 같은 카테고리의 완료된 내 면접을 최신순으로 조회한다. 기준 면접은 빠진다.
     */
    public List<InterviewRecordResponse> comparables(Long memberId, Long interviewId, int page, int size) {
        InterviewSession base = findCompletedOwnedSession(memberId, interviewId);
        return sessionRepository.findByMemberIdAndCategoryIdAndStatusAndIdNotOrderByCreatedAtDescIdDesc(
                        memberId, base.getCategory().getId(), SessionStatus.COMPLETED, base.getId(),
                        PageRequest.of(page, size))
                .stream()
                .map(session -> new InterviewRecordResponse(
                        session.getId(),
                        session.getCategory().getName(),
                        String.valueOf(session.getDifficulty()),
                        session.getTotalScore(),
                        String.valueOf(session.getCompletedAt())))
                .toList();
    }

    /**
     * 두 면접을 질문 단위로 맞춰 비교한다. 같은 질문(questionId)끼리 한 줄로 묶고,
     * 메인 질문은 base의 출제 순서 다음 target에만 있는 질문 순서로, 꼬리 질문은 해당 메인 질문 바로 뒤에 둔다.
     */
    public InterviewCompareResponse compare(Long memberId, Long baseId, Long targetId) {
        if (baseId.equals(targetId)) {
            throw new BusinessException("서로 다른 면접을 골라주세요.", ErrorCode.INVALID_INPUT);
        }
        InterviewSession base = findCompletedOwnedSession(memberId, baseId);
        InterviewSession target = findCompletedOwnedSession(memberId, targetId);
        if (!base.getCategory().getId().equals(target.getCategory().getId())) {
            throw new BusinessException(ErrorCode.COMPARE_CATEGORY_MISMATCH);
        }

        Map<Long, AiFeedback> feedbacks = feedbacksByAnswerId(base, target);
        return new InterviewCompareResponse(
                base.getCategory().getId(),
                base.getCategory().getName(),
                summary(base),
                summary(target),
                diff(base.getTotalScore(), target.getTotalScore()),
                questionComparisons(base.getAnswers(), target.getAnswers(), feedbacks));
    }

    // 다른 회원의 면접이거나 아직 채점이 끝나지 않은 면접은 면접 기록이 아니므로 없는 것으로 본다
    private InterviewSession findCompletedOwnedSession(Long memberId, Long interviewId) {
        return sessionRepository.findWithAnswersById(interviewId)
                .filter(session -> session.getMember().getId().equals(memberId))
                .filter(session -> session.getStatus() == SessionStatus.COMPLETED)
                .orElseThrow(() -> new BusinessException(ErrorCode.SESSION_NOT_FOUND));
    }

    private Map<Long, AiFeedback> feedbacksByAnswerId(InterviewSession base, InterviewSession target) {
        List<Long> answerIds = Stream.concat(base.getAnswers().stream(), target.getAnswers().stream())
                .map(InterviewAnswer::getId)
                .toList();
        if (answerIds.isEmpty()) {
            return Map.of();
        }
        return feedbackRepository.findByAnswerIdIn(answerIds).stream()
                .collect(Collectors.toMap(f -> f.getAnswer().getId(), Function.identity()));
    }

    private List<QuestionComparison> questionComparisons(List<InterviewAnswer> baseAnswers,
                                                         List<InterviewAnswer> targetAnswers,
                                                         Map<Long, AiFeedback> feedbacks) {
        Map<Long, InterviewAnswer> baseByQuestion = byQuestionId(baseAnswers);
        Map<Long, InterviewAnswer> targetByQuestion = byQuestionId(targetAnswers);

        // 메인 질문 id → 그 꼬리 질문 id들. base 순서를 먼저, target에만 있는 것을 뒤에 둔다
        Map<Long, Set<Long>> followUpsByMain = new LinkedHashMap<>();
        Stream.concat(baseAnswers.stream(), targetAnswers.stream())
                .filter(answer -> !answer.isFollowUp())
                .forEach(answer -> followUpsByMain.putIfAbsent(answer.getQuestion().getId(), new LinkedHashSet<>()));
        Stream.concat(baseAnswers.stream(), targetAnswers.stream())
                .filter(InterviewAnswer::isFollowUp)
                .forEach(answer -> followUpsByMain
                        .computeIfAbsent(answer.getParentAnswer().getQuestion().getId(), k -> new LinkedHashSet<>())
                        .add(answer.getQuestion().getId()));

        List<QuestionComparison> result = new ArrayList<>();
        followUpsByMain.forEach((mainQuestionId, followUpIds) -> {
            result.add(row(mainQuestionId, null, baseByQuestion, targetByQuestion, feedbacks));
            followUpIds.forEach(followUpId ->
                    result.add(row(followUpId, mainQuestionId, baseByQuestion, targetByQuestion, feedbacks)));
        });
        return result;
    }

    private QuestionComparison row(Long questionId, Long parentQuestionId,
                                   Map<Long, InterviewAnswer> baseByQuestion,
                                   Map<Long, InterviewAnswer> targetByQuestion,
                                   Map<Long, AiFeedback> feedbacks) {
        InterviewAnswer baseAnswer = baseByQuestion.get(questionId);
        InterviewAnswer targetAnswer = targetByQuestion.get(questionId);
        InterviewAnswer any = baseAnswer != null ? baseAnswer : targetAnswer;
        return new QuestionComparison(
                questionId,
                any.getQuestion().getContent(),
                parentQuestionId != null,
                parentQuestionId,
                snapshot(baseAnswer, feedbacks),
                snapshot(targetAnswer, feedbacks),
                baseAnswer == null || targetAnswer == null ? null : diff(baseAnswer.getScore(), targetAnswer.getScore()));
    }

    // 한 면접 안에서 같은 질문은 한 번만 출제된다 (메인은 중복 출제 금지, 꼬리는 메인 답변당 하나)
    private static Map<Long, InterviewAnswer> byQuestionId(List<InterviewAnswer> answers) {
        return answers.stream()
                .collect(Collectors.toMap(a -> a.getQuestion().getId(), Function.identity(), (a, b) -> a));
    }

    private static AnswerSnapshot snapshot(InterviewAnswer answer, Map<Long, AiFeedback> feedbacks) {
        if (answer == null) {
            return null;
        }
        AiFeedback feedback = feedbacks.get(answer.getId());
        return new AnswerSnapshot(
                answer.getId(),
                answer.getQuestionOrder(),
                answer.getAnswerText(),
                answer.getScore(),
                feedback != null ? feedback.getStrengths() : null,
                feedback != null ? feedback.getImprovements() : null);
    }

    private static InterviewSummary summary(InterviewSession session) {
        return new InterviewSummary(
                session.getId(),
                String.valueOf(session.getDifficulty()),
                session.getTotalScore(),
                session.getCompletedAt());
    }

    private static Integer diff(Integer base, Integer target) {
        return base == null || target == null ? null : target - base;
    }
}
