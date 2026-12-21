package com.example.interview_backend.domain.admin.member.service;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.config.JpaAuditingConfig;
import com.example.interview_backend.domain.admin.member.dto.AdminMemberDetailResponse;
import com.example.interview_backend.domain.admin.member.dto.AdminMemberSummaryResponse;
import com.example.interview_backend.domain.category.Category;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.member.entity.MemberRole;
import com.example.interview_backend.domain.question.QuestionDifficulty;
import com.example.interview_backend.domain.questionsubmission.entity.QuestionSubmission;
import com.example.interview_backend.domain.questionsubmission.entity.QuestionSubmissionStatus;
import com.example.interview_backend.support.MySqlTestcontainersConfig;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({MySqlTestcontainersConfig.class, JpaAuditingConfig.class, AdminMemberService.class})
class AdminMemberServiceTest {

    @Autowired
    AdminMemberService service;

    @Autowired
    EntityManager em;

    Member kim;
    Member lee;
    Member percent;

    @BeforeEach
    void setUp() {
        kim = Member.createLocal("kim@test.com", "hash", "김개발", "0001", Instant.now());
        lee = Member.createLocal("lee@sample.com", "hash", "이백엔드", "0001", Instant.now());
        percent = Member.createLocal("p@test.com", "hash", "100%합격", "0001", Instant.now());
        em.persist(kim);
        em.persist(lee);
        em.persist(percent);
        em.flush();
        em.clear();
    }

    @Test
    void 이메일이나_닉네임_일부로_최근_가입순_검색한다() {
        assertThat(service.search("test.com", null, null, 0, 10).content())
                .extracting(AdminMemberSummaryResponse::id).containsExactly(percent.getId(), kim.getId());
        assertThat(service.search("백엔드", null, null, 0, 10).content())
                .extracting(AdminMemberSummaryResponse::id).containsExactly(lee.getId());
        assertThat(service.search(null, null, null, 0, 10).totalElements()).isEqualTo(3);
    }

    @Test
    void 검색어의_퍼센트는_와일드카드가_아니라_글자로_찾는다() {
        assertThat(service.search("0%합", null, null, 0, 10).content())
                .extracting(AdminMemberSummaryResponse::id).containsExactly(percent.getId());
        assertThat(service.search("%", null, null, 0, 10).content())
                .extracting(AdminMemberSummaryResponse::id).containsExactly(percent.getId());
    }

    @Test
    void 역할로_거를_수_있다() {
        assertThat(service.search(null, null, MemberRole.ADMIN, 0, 10).content()).isEmpty();
        assertThat(service.search(null, null, MemberRole.USER, 0, 10).totalElements()).isEqualTo(3);
    }

    @Test
    void 상세에는_질문_건의_수가_상태별로_채워진다() {
        Category category = new Category("네트워크", null);
        em.persist(category);
        Member kimRef = em.find(Member.class, kim.getId());
        em.persist(QuestionSubmission.create(kimRef, category, QuestionDifficulty.BEGINNER, "질문1", null));
        QuestionSubmission canceled = QuestionSubmission.create(kimRef, category, QuestionDifficulty.BEGINNER,
                "질문2", null);
        canceled.cancel(kim.getId());
        em.persist(canceled);
        em.flush();
        em.clear();

        AdminMemberDetailResponse detail = service.detail(kim.getId());

        assertThat(detail.email()).isEqualTo("kim@test.com");
        assertThat(detail.questionSubmissions())
                .containsEntry(QuestionSubmissionStatus.PENDING, 1L)
                .containsEntry(QuestionSubmissionStatus.CANCELED, 1L)
                .containsEntry(QuestionSubmissionStatus.APPROVED, 0L);
        assertThat(detail.interviews().total()).isZero();
    }

    @Test
    void 없는_회원은_404() {
        assertThatThrownBy(() -> service.detail(-1L))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.MEMBER_NOT_FOUND);
    }
}
