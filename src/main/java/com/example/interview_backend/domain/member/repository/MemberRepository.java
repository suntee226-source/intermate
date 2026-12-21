package com.example.interview_backend.domain.member.repository;

import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.member.entity.Provider;
import jakarta.persistence.LockModeType;
import com.example.interview_backend.domain.member.entity.MemberRole;
import com.example.interview_backend.domain.member.entity.MemberStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {


    /**
        JPA 기본 메서드를 안쓰고 별도 커스텀 쿼리 사용 이유 : 소셜 로그인 도입하면 소셜 회원이 같은 주소를 쓰고 있어도 이메일 가입을 막지 않기 위함. provider가 다르면 별개 계정이라는 설계
     */
    @Query("select count(m) > 0 from Member m where m.email = :email and m.passwordHash is not null")
    boolean existsLoginAccountByEmail(@Param("email") String email);

    boolean existsByNicknameAndNicknameTag(String nickname, String nicknameTag);

    @Query("select m.nicknameTag from Member m where m.nickname = :nickname")
    List<String> findNicknameTagsByNickname(@Param("nickname") String nickname);

    Optional<Member> findByProviderAndProviderId(Provider provider, String providerId);

    @Query("select m from Member m where m.email = :email and m.passwordHash is not null")
    Optional<Member> findLoginAccountByEmail(@Param("email") String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Member m where m.id = :id")
    Optional<Member> findByIdForUpdate(@Param("id") Long id);

    /**
     * 관리자 회원 목록 (#79). 조건이 null 이면 그 조건은 보지 않는다.
     * pattern 은 이메일·닉네임 부분 일치용 LIKE 패턴이며, '!' 로 와일드카드를 이스케이프해 넘긴다
     */
    @Query(value = """
            select m from Member m
            where (:pattern is null or m.email like :pattern escape '!' or m.nickname like :pattern escape '!')
              and (:status is null or m.status = :status)
              and (:role is null or m.role = :role)
            order by m.id desc
            """,
            countQuery = """
            select count(m) from Member m
            where (:pattern is null or m.email like :pattern escape '!' or m.nickname like :pattern escape '!')
              and (:status is null or m.status = :status)
              and (:role is null or m.role = :role)
            """)
    Page<Member> searchForAdmin(@Param("pattern") String pattern,
                                @Param("status") MemberStatus status,
                                @Param("role") MemberRole role,
                                Pageable pageable);
}
