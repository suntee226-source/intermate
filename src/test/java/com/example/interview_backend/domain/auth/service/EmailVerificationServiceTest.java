package com.example.interview_backend.domain.auth.service;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.domain.auth.entity.EmailVerification;
import com.example.interview_backend.domain.auth.entity.VerificationPurpose;
import com.example.interview_backend.domain.auth.mail.VerificationMailSender;
import com.example.interview_backend.domain.auth.repository.EmailVerificationRepository;
import com.example.interview_backend.domain.member.entity.Member;
import com.example.interview_backend.domain.member.repository.MemberRepository;
import com.example.interview_backend.security.email.EmailVerificationProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class EmailVerificationServiceTest {

    private static final String EMAIL = "user@intermate.site";
    private static final EmailVerificationProperties PROPERTIES = new EmailVerificationProperties(
            Duration.ofMinutes(5), Duration.ofSeconds(60), 5, Duration.ofMinutes(30));

    @Mock EmailVerificationRepository emailVerificationRepository;
    @Mock MemberRepository memberRepository;
    @Mock VerificationCodeGenerator codeGenerator;
    @Mock VerificationMailSender mailSender;
    EmailVerificationService service;

    @BeforeEach
    void setUp() {
        service = new EmailVerificationService(
                emailVerificationRepository, memberRepository, codeGenerator, mailSender, PROPERTIES);
    }

    @Test
    void 비밀번호_재설정_코드는_활성_이메일_계정에_재설정_목적으로_보낸다() {
        given(codeGenerator.generate()).willReturn("123456");
        given(memberRepository.findLoginAccountByEmail(EMAIL))
                .willReturn(Optional.of(Member.createLocal(EMAIL, "hash", "회원", "0001", Instant.now())));

        service.sendPasswordReset(" User@Intermate.site ");

        ArgumentCaptor<EmailVerification> saved = ArgumentCaptor.forClass(EmailVerification.class);
        verify(emailVerificationRepository).save(saved.capture());
        assertThat(saved.getValue().getPurpose()).isEqualTo(VerificationPurpose.PASSWORD_RESET);
        verify(mailSender).sendVerificationCode(EMAIL, "123456", VerificationPurpose.PASSWORD_RESET);
    }

    @Test
    void 재설정할_계정이_없어도_성공으로_끝내고_메일만_보내지_않는다() {
        given(codeGenerator.generate()).willReturn("123456");
        given(memberRepository.findLoginAccountByEmail(EMAIL)).willReturn(Optional.empty());

        service.sendPasswordReset(EMAIL);

        // 쿨다운 응답을 계정 유무와 같게 하려고 기록은 남긴다
        verify(emailVerificationRepository).save(any(EmailVerification.class));
        verifyNoInteractions(mailSender);
    }

    @Test
    void 재설정_코드도_재발송_쿨다운을_지킨다() {
        EmailVerification recent = EmailVerification.issue(EMAIL, VerificationPurpose.PASSWORD_RESET, "hash",
                Instant.now().plusSeconds(300));
        ReflectionTestUtils.setField(recent, "createdAt", Instant.now());
        given(emailVerificationRepository.findTopByEmailAndPurposeOrderByIdDesc(EMAIL, VerificationPurpose.PASSWORD_RESET))
                .willReturn(Optional.of(recent));

        assertThatThrownBy(() -> service.sendPasswordReset(EMAIL))
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.EMAIL_SEND_TOO_FREQUENT);
        verifyNoInteractions(mailSender);
    }

    @Test
    void 회원가입_인증은_재설정_인증을_찾지_않는다() {
        given(emailVerificationRepository.findTopByEmailAndPurposeOrderByIdDesc(EMAIL, VerificationPurpose.SIGNUP))
                .willReturn(Optional.empty());

        assertThatThrownBy(() -> service.verify(EMAIL, "123456"))
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.VERIFICATION_CODE_NOT_FOUND);
    }
}
