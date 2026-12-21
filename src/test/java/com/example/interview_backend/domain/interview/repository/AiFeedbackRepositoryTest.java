package com.example.interview_backend.domain.interview.repository;

import com.example.interview_backend.config.JpaAuditingConfig;
import com.example.interview_backend.domain.category.Category;
import com.example.interview_backend.domain.grading.Coverage;
import com.example.interview_backend.domain.grading.JudgementsJsonConverter;
import com.example.interview_backend.domain.grading.dto.Judgements;
import com.example.interview_backend.domain.grading.dto.KeyPointJudgement;
import com.example.interview_backend.domain.grading.dto.TechnicalGradingResult;
import com.example.interview_backend.domain.interview.entity.AiFeedback;
import com.example.interview_backend.domain.interview.entity.AnswerStatus;
import com.example.interview_backend.domain.interview.entity.InterviewAnswer;
import com.example.interview_backend.domain.interview.entity.InterviewSession;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.question.Question;
import com.example.interview_backend.domain.question.QuestionDifficulty;
import com.example.interview_backend.support.MySqlTestcontainersConfig;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({MySqlTestcontainersConfig.class, JpaAuditingConfig.class})
class AiFeedbackRepositoryTest {

    @Autowired
    InterviewSessionRepository sessionRepository;

    @Autowired
    AiFeedbackRepository feedbackRepository;

    @Autowired
    EntityManager em;

    JudgementsJsonConverter converter = new JudgementsJsonConverter(JsonMapper.builder().build());

    @Test
    void 채점된_답변과_JSON_판정_결과를_저장하고_조회한다() {
        Member member = Member.createLocal("tester@example.com", "hash", "테스터", "0001", Instant.now());
        em.persist(member);
        Category category = new Category("백엔드", null);
        em.persist(category);
        Question question = Question.technical(category, "질문", "요지", QuestionDifficulty.BEGINNER);
        question.addKeyPoint("KP1", "포인트", 100);
        question.activate();
        em.persist(question);

        InterviewSession session = sessionRepository.save(
                InterviewSession.start(member, category, QuestionDifficulty.BEGINNER, List.of(question)));
        InterviewAnswer answer = session.getAnswers().getFirst();
        answer.submit("지원자 답변");
        answer.complete(80);
        TechnicalGradingResult result = new TechnicalGradingResult(
                List.of(new KeyPointJudgement("KP1", Coverage.FULL, "지원자 답변")),
                List.of(), List.of(), List.of("잘한 점"), List.of("보완할 점"), false);
        String judgements = converter.toJson(result);
        feedbackRepository.save(AiFeedback.create(answer, judgements, "잘한 점", "보완할 점",
                false, "scoring-v1", "technical-v1", "gpt-5-mini"));
        em.flush();
        em.clear();

        AiFeedback found = feedbackRepository.findByAnswerId(answer.getId()).orElseThrow();

        // MySQL JSON 컬럼은 저장 시 공백·키 순서를 정규화하므로 다시 읽어 값으로 비교한다
        assertThat(converter.fromJson(found.getJudgements())).isEqualTo(Judgements.from(result));
        assertThat(found.getScoringPolicyVersion()).isEqualTo("scoring-v1");
        assertThat(found.getPromptVersion()).isEqualTo("technical-v1");
        assertThat(found.getAnswer().getStatus()).isEqualTo(AnswerStatus.COMPLETED);
        assertThat(found.getAnswer().getScore()).isEqualTo(80);
        assertThat(found.getCreatedAt()).isNotNull();
    }
}
