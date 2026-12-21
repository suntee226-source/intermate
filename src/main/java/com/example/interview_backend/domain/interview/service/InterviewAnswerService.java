package com.example.interview_backend.domain.interview.service;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.domain.interview.dto.AnswerGradingResponse;
import com.example.interview_backend.domain.interview.entity.InterviewAnswer;
import com.example.interview_backend.domain.interview.event.AnswerSubmittedEvent;
import com.example.interview_backend.domain.interview.repository.InterviewAnswerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class InterviewAnswerService {

    private final InterviewAnswerRepository answerRepository;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * 답변을 제출하고 GRADING으로 바꾼다. 채점은 커밋 후 비동기로 시작된다 (GradingEventListener).
     * 채점에 실패한(FAILED) 답변도 다시 제출할 수 있고, 면접을 끝내고 채점 중(GRADING)인 면접에서도
     * 실패한 답변은 다시 제출할 수 있다.
     */
    @Transactional
    public AnswerGradingResponse submit(Long memberId, Long answerId, String answerText) {
        InterviewAnswer answer = findOwnedAnswer(memberId, answerId);
        answer.getSession().requireAcceptingSubmission(answer);

        answer.submit(answerText);
        eventPublisher.publishEvent(new AnswerSubmittedEvent(answer.getId()));
        return AnswerGradingResponse.of(answer);
    }

    @Transactional(readOnly = true)
    public AnswerGradingResponse getGrading(Long memberId, Long answerId) {
        InterviewAnswer answer = findOwnedAnswer(memberId, answerId);
        InterviewAnswer followUp = answer.isFollowUp() ? null
                : answerRepository.findWithQuestionByParentAnswerId(answerId).orElse(null);
        return AnswerGradingResponse.of(answer, followUp);
    }

    /**
     * 다른 회원의 답변은 없는 답변과 똑같이 404로 응답해 존재 여부를 드러내지 않는다.
     */
    private InterviewAnswer findOwnedAnswer(Long memberId, Long answerId) {
        return answerRepository.findWithSessionById(answerId)
                .filter(answer -> answer.getSession().getMember().getId().equals(memberId))
                .orElseThrow(() -> new BusinessException(ErrorCode.ANSWER_NOT_FOUND));
    }
}
