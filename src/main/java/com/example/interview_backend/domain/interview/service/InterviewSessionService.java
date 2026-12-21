package com.example.interview_backend.domain.interview.service;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.domain.board.dto.PageResponse;
import com.example.interview_backend.domain.category.Category;
import com.example.interview_backend.domain.category.repository.CategoryRepository;
import com.example.interview_backend.domain.category.service.CategoryService;
import com.example.interview_backend.domain.grading.SessionScoreCalculator;
import com.example.interview_backend.domain.interview.dto.MySessionResponse;
import com.example.interview_backend.domain.interview.dto.SessionProgress;
import com.example.interview_backend.domain.interview.dto.SessionResponse;
import com.example.interview_backend.domain.interview.dto.SessionStartRequest;
import com.example.interview_backend.domain.interview.entity.AiFeedback;
import com.example.interview_backend.domain.interview.entity.InterviewAnswer;
import com.example.interview_backend.domain.interview.entity.InterviewSession;
import com.example.interview_backend.domain.interview.entity.SessionStatus;
import com.example.interview_backend.domain.interview.repository.AiFeedbackRepository;
import com.example.interview_backend.domain.interview.repository.InterviewAnswerRepository;
import com.example.interview_backend.domain.interview.repository.InterviewSessionRepository;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.member.repository.MemberRepository;
import com.example.interview_backend.domain.question.Question;
import com.example.interview_backend.domain.question.QuestionType;
import com.example.interview_backend.domain.question.repository.QuestionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InterviewSessionService {

    private final InterviewSessionRepository sessionRepository;
    private final CategoryRepository categoryRepository;
    private final CategoryService categoryService;
    private final QuestionRepository questionRepository;
    private final MemberRepository memberRepository;
    private final AiFeedbackRepository feedbackRepository;
    private final InterviewAnswerRepository answerRepository;
    private final SessionScoreCalculator scoreCalculator;

    /**
     * 고른 카테고리(하위 포함)·난이도의 활성 메인 기술 질문 중에서 무작위로 출제해 면접을 시작한다.
     * 회원당 진행 중 면접은 하나뿐이다. 같은 회원의 시작 요청이 동시에 와도 회원 행 락으로 순서대로 처리해
     * 두 번째 요청은 첫 번째가 만든 면접을 보고 409(ACTIVE_SESSION_EXISTS)를 받는다.
     */
    @Transactional
    public SessionResponse start(Long memberId, SessionStartRequest request) {
        Member member = lockMember(memberId);
        requireNoActiveSession(memberId);

        Set<Long> categoryIds = categoryService.getSelfAndDescendantIds(request.categoryId());
        int questionCount = request.questionCountOrDefault();

        List<Long> candidateIds = new ArrayList<>(
                questionRepository.findCandidateIds(categoryIds, request.difficulty(), QuestionType.TECHNICAL));
        if (candidateIds.size() < questionCount) {
            throw new BusinessException(ErrorCode.NOT_ENOUGH_QUESTIONS);
        }
        Collections.shuffle(candidateIds);
        List<Long> pickedIds = candidateIds.subList(0, questionCount);
        
        Map<Long, Question> questionsById = questionRepository.findAllById(pickedIds).stream()
                .collect(Collectors.toMap(Question::getId, Function.identity()));
        List<Question> questions = pickedIds.stream().map(questionsById::get).toList();

        Category category = categoryRepository.getReferenceById(request.categoryId());
        InterviewSession session = sessionRepository.save(InterviewSession.start(
                member, category, request.difficulty(), questions));
        return SessionResponse.of(session, Map.of());
    }

    /**
     * 채점까지 끝난(COMPLETED) 면접과 같은 메인 질문을 같은 순서로 출제해 새 면접을 시작한다.
     * 카테고리·난이도는 원래 면접 값을 쓰고, 꼬리 질문은 새 면접에서 채점 결과에 따라 다시 출제된다.
     * 그 사이 출제가 중단된(비활성) 질문은 빼고 시작하며, 남는 질문이 없으면 409(NO_RETRY_QUESTIONS)를 던진다.
     * 진행 중 면접을 하나로 제한하는 것은 {@link #start}와 같다.
     */
    @Transactional
    public SessionResponse retry(Long memberId, Long sessionId) {
        Member member = lockMember(memberId);
        InterviewSession original = findOwnedSession(memberId, sessionId);
        if (original.getStatus() != SessionStatus.COMPLETED) {
            throw new BusinessException(ErrorCode.SESSION_NOT_COMPLETED);
        }
        requireNoActiveSession(memberId);

        // answers는 출제 순서(questionOrder)로 정렬돼 있다
        List<Question> questions = original.getAnswers().stream()
                .filter(answer -> !answer.isFollowUp())
                .map(InterviewAnswer::getQuestion)
                .filter(Question::isActive)
                .toList();
        if (questions.isEmpty()) {
            throw new BusinessException(ErrorCode.NO_RETRY_QUESTIONS);
        }

        InterviewSession session = sessionRepository.save(InterviewSession.start(
                member, original.getCategory(), original.getDifficulty(), questions));
        return SessionResponse.of(session, Map.of());
    }

    // 같은 회원의 시작·재면접 요청이 동시에 와도 진행 중 면접 확인과 생성이 순서대로 처리되도록 회원 행을 잠근다
    private Member lockMember(Long memberId) {
        return memberRepository.findByIdForUpdate(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
    }

    private void requireNoActiveSession(Long memberId) {
        if (sessionRepository.existsByMemberIdAndStatus(memberId, SessionStatus.IN_PROGRESS)) {
            throw new BusinessException(ErrorCode.ACTIVE_SESSION_EXISTS);
        }
    }

    /**
     * 내 면접 목록을 최신순으로 조회한다. status가 null이면 모든 상태를 조회한다.
     * 진행률은 현재 페이지의 면접만 한 번에 집계한다.
     */
    @Transactional(readOnly = true)
    public PageResponse<MySessionResponse> list(Long memberId, SessionStatus status, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<InterviewSession> sessions = status == null
                ? sessionRepository.findByMemberIdOrderByCreatedAtDescIdDesc(memberId, pageable)
                : sessionRepository.findByMemberIdAndStatusOrderByCreatedAtDescIdDesc(memberId, status, pageable);
        if (sessions.isEmpty()) {
            return PageResponse.from(sessions.map(session -> null));
        }

        List<Long> sessionIds = sessions.getContent().stream().map(InterviewSession::getId).toList();
        Map<Long, SessionProgress> progressBySessionId = answerRepository.findProgressBySessionIds(sessionIds).stream()
                .collect(Collectors.toMap(SessionProgress::sessionId, Function.identity()));
        return PageResponse.from(
                sessions.map(session -> {
                    SessionProgress progress = progressBySessionId.get(session.getId());
                    return MySessionResponse.of(session,
                            progress == null ? 0 : (int) progress.totalQuestions(),
                            progress == null ? 0 : (int) progress.answeredCount());
                })
        );
    }

    @Transactional(readOnly = true)
    public SessionResponse get(Long memberId, Long sessionId) {
        return toResponse(findOwnedSession(memberId, sessionId));
    }

    /**
     * 면접을 끝낸다. 모두 채점됐으면 바로 COMPLETED, 채점 중인 답변이 남았으면 GRADING이 되고
     * 마지막 채점이 끝날 때 COMPLETED가 된다.
     * <p>
     * 채점 스레드가 마지막 답변을 저장하는 것과 겹치면 서로 상대가 마무리할 거라 보고 GRADING에 남을 수 있어,
     * 채점 결과 저장과 똑같이 답변을 읽기 전에 세션 행을 먼저 잠근다.
     */
    @Transactional
    public SessionResponse complete(Long memberId, Long sessionId) {
        sessionRepository.findByIdForUpdate(sessionId);
        InterviewSession session = findOwnedSession(memberId, sessionId);
        session.complete(scoreCalculator);
        return toResponse(session);
    }

    @Transactional
    public void abandon(Long memberId, Long sessionId) {
        InterviewSession session = findOwnedSession(memberId, sessionId);
        session.abandon();
    }

    private InterviewSession findOwnedSession(Long memberId, Long sessionId) {
        return sessionRepository.findWithAnswersById(sessionId)
                .filter(session -> session.getMember().getId().equals(memberId))
                .orElseThrow(() -> new BusinessException(ErrorCode.SESSION_NOT_FOUND));
    }

    private SessionResponse toResponse(InterviewSession session) {
        // 피드백은 완료된 면접에만 보여주므로 진행 중이면 조회하지 않는다
        if (session.getStatus() != SessionStatus.COMPLETED) {
            return SessionResponse.of(session, Map.of());
        }
        List<Long> answerIds = session.getAnswers().stream().map(InterviewAnswer::getId).toList();
        Map<Long, AiFeedback> feedbackByAnswerId = feedbackRepository.findByAnswerIdIn(answerIds).stream()
                .collect(Collectors.toMap(f -> f.getAnswer().getId(), Function.identity()));
        return SessionResponse.of(session, feedbackByAnswerId);
    }
}
