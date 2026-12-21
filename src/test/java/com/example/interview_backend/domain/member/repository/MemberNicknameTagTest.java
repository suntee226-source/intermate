package com.example.interview_backend.domain.member.repository;

import com.example.interview_backend.config.JpaAuditingConfig;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.support.MySqlTestcontainersConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({MySqlTestcontainersConfig.class, JpaAuditingConfig.class})
class MemberNicknameTagTest {

    @Autowired
    MemberRepository memberRepository;

    @Test
    void 태그가_다르면_같은_닉네임을_쓸_수_있다() {
        memberRepository.saveAndFlush(Member.createLocal("a@test.com", "hash", "개발자", "0001", Instant.now()));
        memberRepository.saveAndFlush(Member.createLocal("b@test.com", "hash", "개발자", "0002", Instant.now()));

        assertThat(memberRepository.findNicknameTagsByNickname("개발자")).containsExactlyInAnyOrder("0001", "0002");
        assertThat(memberRepository.existsByNicknameAndNicknameTag("개발자", "0001")).isTrue();
        assertThat(memberRepository.existsByNicknameAndNicknameTag("개발자", "0003")).isFalse();
    }

    @Test
    void 닉네임과_태그가_모두_같으면_막힌다() {
        memberRepository.saveAndFlush(Member.createLocal("a@test.com", "hash", "개발자", "0001", Instant.now()));

        assertThatThrownBy(() -> memberRepository.saveAndFlush(
                Member.createLocal("b@test.com", "hash", "개발자", "0001", Instant.now())))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
