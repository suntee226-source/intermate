package com.example.interview_backend.domain.admin.question.service;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.config.JpaAuditingConfig;
import com.example.interview_backend.domain.admin.question.dto.AdminQuestionSubmissionResponse;
import com.example.interview_backend.domain.admin.question.dto.QuestionSubmissionApproveRequest;
import com.example.interview_backend.domain.admin.question.dto.QuestionSubmissionApproveRequest.KeyPoint;
import com.example.interview_backend.domain.admin.question.dto.QuestionSubmissionApproveRequest.Misconception;
import com.example.interview_backend.domain.admin.question.dto.QuestionSubmissionRejectRequest;
import com.example.interview_backend.domain.admin.question.dto.SimilarQuestionResponse;
import com.example.interview_backend.domain.admin.question.dto.SimilarQuestionSearchResponse;
import com.example.interview_backend.domain.category.Category;
import com.example.interview_backend.domain.grading.ScoringProperties;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.question.CriterionKind;
import com.example.interview_backend.domain.question.Question;
import com.example.interview_backend.domain.question.QuestionCriterion;
import com.example.interview_backend.domain.question.QuestionDifficulty;
import com.example.interview_backend.domain.question.repository.QuestionRepository;
import com.example.interview_backend.domain.question.repository.SimilarQuestionQuery.SimilarQuestionCandidate;
import com.example.interview_backend.domain.questionsubmission.entity.QuestionSubmission;
import com.example.interview_backend.domain.questionsubmission.entity.QuestionSubmissionStatus;
import com.example.interview_backend.support.MySqlTestcontainersConfig;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({MySqlTestcontainersConfig.class, JpaAuditingConfig.class,
        AdminQuestionSubmissionService.class, SimilarQuestionService.class,
        AdminQuestionSubmissionServiceTest.ScoringConfig.class})
class AdminQuestionSubmissionServiceTest {

    @TestConfiguration
    static class ScoringConfig {
        @Bean
        ScoringProperties scoringProperties() {
            return new ScoringProperties(); // 만점 100
        }
    }

    @Autowired
    AdminQuestionSubmissionService service;

    @Autowired
    QuestionRepository questionRepository;

    @Autowired
    EntityManager em;

    Member submitter;
    Member admin;
    Category network;
    Category database;
    QuestionSubmission submission;

    @BeforeEach
    void setUp() {
        submitter = Member.createLocal("user@test.com", "hash", "사용자", "0001", Instant.now());
        admin = Member.createLocal("admin@test.com", "hash", "관리자", "0001", Instant.now());
        network = new Category("네트워크", null);
        database = new Category("데이터베이스", null);
        List.of(submitter, admin, network, database).forEach(em::persist);
        submission = QuestionSubmission.create(submitter, network, QuestionDifficulty.BEGINNER,
                "TCP와 UDP의 차이는 무엇인가요?", "연결 지향 여부");
        em.persist(submission);
        em.flush();
        em.clear();
    }

    @Test
    void 승인하면_질문과_채점_기준을_만들고_건의에_연결한다() {
        QuestionSubmissionApproveRequest request = approveRequest(database.getId(), true,
                List.of(new KeyPoint("연결 지향 vs 비연결", 60), new KeyPoint("신뢰성 보장 여부", 40)),
                List.of(new Misconception("UDP 가 항상 더 빠르다", 10)));

        AdminQuestionSubmissionResponse response = service.approve(admin.getId(), submission.getId(), request);
        em.flush();
        em.clear();

        assertThat(response.status()).isEqualTo(QuestionSubmissionStatus.APPROVED);
        assertThat(response.reviewerId()).isEqualTo(admin.getId());
        Question question = questionRepository.findForGradingById(response.approvedQuestionId()).orElseThrow();
        assertThat(question.getContent()).isEqualTo("TCP와 UDP의 차이를 설명해주세요");
        assertThat(question.getCategory().getId()).isEqualTo(database.getId());
        assertThat(question.getDifficulty()).isEqualTo(QuestionDifficulty.INTERMEDIATE);
        assertThat(question.isActive()).isTrue();
        assertThat(question.isFollowUp()).isFalse();
        assertThat(question.getCriteria())
                .extracting(QuestionCriterion::getKind, QuestionCriterion::getCode,
                        QuestionCriterion::getWeight, QuestionCriterion::getPenalty)
                .containsExactly(
                        tuple(CriterionKind.KEY_POINT, "KP1", 60, null),
                        tuple(CriterionKind.KEY_POINT, "KP2", 40, null),
                        tuple(CriterionKind.MISCONCEPTION, "MC1", null, 10));
    }

    @Test
    void activate_가_false_면_비활성으로_저장한다() {
        AdminQuestionSubmissionResponse response = service.approve(admin.getId(), submission.getId(),
                approveRequest(network.getId(), false, List.of(new KeyPoint("포인트", 100)), null));

        assertThat(questionRepository.findForGradingById(response.approvedQuestionId()).orElseThrow().isActive())
                .isFalse();
    }

    @Test
    void 핵심_포인트_weight_합이_만점이_아니면_반영하지_않는다() {
        long before = questionRepository.count();

        assertThatThrownBy(() -> service.approve(admin.getId(), submission.getId(),
                approveRequest(network.getId(), true, List.of(new KeyPoint("포인트", 90)), null)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_QUESTION_CRITERIA);
        assertThat(questionRepository.count()).isEqualTo(before);
    }

    @Test
    void 이미_처리된_건의는_승인하거나_반려할_수_없다() {
        service.reject(admin.getId(), submission.getId(), new QuestionSubmissionRejectRequest("중복 질문"));
        em.flush();
        em.clear();

        assertThatThrownBy(() -> service.approve(admin.getId(), submission.getId(),
                approveRequest(network.getId(), true, List.of(new KeyPoint("포인트", 100)), null)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.QUESTION_SUBMISSION_ALREADY_REVIEWED);
        AdminQuestionSubmissionResponse detail = service.detail(submission.getId());
        assertThat(detail.status()).isEqualTo(QuestionSubmissionStatus.REJECTED);
        assertThat(detail.reviewComment()).isEqualTo("중복 질문");
        assertThat(detail.approvedQuestionId()).isNull();
    }

    @Test
    void 목록은_상태로_거를_수_있다() {
        QuestionSubmission other = QuestionSubmission.create(em.find(Member.class, submitter.getId()),
                em.find(Category.class, network.getId()), QuestionDifficulty.BEGINNER, "다른 건의", null);
        em.persist(other);
        service.reject(admin.getId(), other.getId(), new QuestionSubmissionRejectRequest("반려"));
        em.flush();
        em.clear();

        assertThat(service.list(QuestionSubmissionStatus.PENDING, 0, 10).content())
                .extracting(AdminQuestionSubmissionResponse::id).containsExactly(submission.getId());
        assertThat(service.list(null, 0, 10).totalElements()).isEqualTo(2);
    }

    @Test
    void 건의와_비슷한_기존_질문을_유사도_순으로_찾는다() {
        Category networkRef = em.find(Category.class, network.getId());
        Question same = persistQuestion(networkRef, "TCP와 UDP의 차이점을 설명해주세요", true);
        Question partial = persistQuestion(networkRef, "TCP 3-way handshake 과정을 설명해주세요", false);
        persistQuestion(networkRef, "HTTP 와 HTTPS 의 차이는 무엇인가요?", true);
        Question followUp = same.addFollowUp("UDP 를 쓰는 서비스 예시는?", null, null);
        em.flush();
        em.clear();

        SimilarQuestionSearchResponse result = service.similarQuestions(submission.getId(), 10);

        assertThat(result.keywords()).containsExactly("tcp", "udp");
        assertThat(result.questions()).extracting(SimilarQuestionResponse::questionId)
                .containsExactly(same.getId(), followUp.getId(), partial.getId());
        SimilarQuestionResponse top = result.questions().getFirst();
        assertThat(top.matchedKeywords()).containsExactly("tcp", "udp");
        assertThat(top.similarity()).isGreaterThan(result.questions().get(1).similarity());
        assertThat(result.questions().get(1).parentQuestionId()).isEqualTo(same.getId());
        assertThat(result.questions().get(2).active()).isFalse();
    }

    @Test
    void LIKE_와일드카드가_든_키워드도_글자_그대로_찾는다() {
        Category networkRef = em.find(Category.class, network.getId());
        Question literal = persistQuestion(networkRef, "점유율_통계 쿼리", true);
        persistQuestion(networkRef, "점유율X통계 쿼리", true);
        em.flush();
        em.clear();

        assertThat(questionRepository.findSimilarCandidates(List.of("점유율_통계"), 10))
                .extracting(SimilarQuestionCandidate::id).containsExactly(literal.getId());
    }

    private Question persistQuestion(Category category, String content, boolean active) {
        Question question = Question.technical(category, content, null, QuestionDifficulty.BEGINNER);
        question.addKeyPoint("KP1", "포인트", 100);
        if (active) {
            question.activate();
        }
        em.persist(question);
        return question;
    }

    private static QuestionSubmissionApproveRequest approveRequest(Long categoryId, boolean activate,
                                                                   List<KeyPoint> keyPoints,
                                                                   List<Misconception> misconceptions) {
        return new QuestionSubmissionApproveRequest(categoryId, QuestionDifficulty.INTERMEDIATE,
                " TCP와 UDP의 차이를 설명해주세요 ", "TCP 는 연결 지향, UDP 는 비연결", keyPoints, misconceptions,
                activate, null);
    }
}
