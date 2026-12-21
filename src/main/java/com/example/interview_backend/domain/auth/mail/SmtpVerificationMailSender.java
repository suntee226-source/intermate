package com.example.interview_backend.domain.auth.mail;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.domain.auth.entity.VerificationPurpose;
import com.example.interview_backend.security.email.EmailVerificationProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/**
 * 인증 코드 메일을 텍스트 본문과 HTML 본문을 함께 담은 multipart 메일로 보낸다.
 * HTML 을 못 보여주는 클라이언트는 텍스트 본문을 보여준다.
 */
@Slf4j
@Component
public class SmtpVerificationMailSender implements VerificationMailSender {

    static final String SIGNUP_SUBJECT = "[InterMate] 이메일 인증 코드";
    static final String PASSWORD_RESET_SUBJECT = "[InterMate] 비밀번호 재설정 코드";
    static final String SENDER_NAME = "InterMate";
    private static final String HTML_TEMPLATE_PATH = "mail/verification-code.html";

    private final JavaMailSender mailSender;
    private final EmailVerificationProperties properties;
    private final String from;
    private final String htmlTemplate;

    public SmtpVerificationMailSender(JavaMailSender mailSender,
                                      EmailVerificationProperties properties,
                                      @Value("${spring.mail.username}") String from) {
        this.mailSender = mailSender;
        this.properties = properties;
        this.from = from;
        this.htmlTemplate = loadTemplate(); // 템플릿이 없으면 기동 단계에서 실패시킨다
    }

    @Override
    public void sendVerificationCode(String to, String code, VerificationPurpose purpose) {
        long minutes = properties.codeTtl().toMinutes();
        Content content = Content.of(purpose);
        try {
            // 준비 단계의 MessagingException·인코딩 예외도 MailException(MailPreparationException)으로 감싸져 나온다
            mailSender.send(mimeMessage -> {
                MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, StandardCharsets.UTF_8.name());
                helper.setFrom(from, SENDER_NAME);
                helper.setTo(to);
                helper.setSubject(content.subject());
                helper.setText(buildText(content, code, minutes), buildHtml(content, code, minutes));
            });
        } catch (MailException e) {
            log.error("Verification mail send failed. to={}", to, e);
            throw new BusinessException(ErrorCode.EMAIL_SEND_FAILED);
        }
    }

    private String buildText(Content content, String code, long minutes) {
        return """
                안녕하세요, InterMate 입니다.

                %s 아래 인증 코드를 %d분 안에 입력해주세요.

                인증 코드: %s

                본인이 요청하지 않았다면 이 메일을 무시해주세요.
                """.formatted(content.guide(), minutes, code);
    }

    private String buildHtml(Content content, String code, long minutes) {
        // 사용자 입력이 아닌 상수 문구라도 템플릿에 넣는 값은 모두 이스케이프한다
        return htmlTemplate
                .replace("{{title}}", HtmlUtils.htmlEscape(content.title()))
                .replace("{{guide}}", HtmlUtils.htmlEscape(content.guide()))
                .replace("{{code}}", HtmlUtils.htmlEscape(code))
                .replace("{{minutes}}", String.valueOf(minutes));
    }

    /** 목적별 제목·본문 문구 */
    private record Content(String subject, String title, String guide) {
        static Content of(VerificationPurpose purpose) {
            return switch (purpose) {
                case SIGNUP -> new Content(SIGNUP_SUBJECT, "이메일 인증 코드",
                        "회원가입 화면에");
                case PASSWORD_RESET -> new Content(PASSWORD_RESET_SUBJECT, "비밀번호 재설정 코드",
                        "비밀번호 재설정 화면에");
            };
        }
    }

    private static String loadTemplate() {
        try {
            return new ClassPathResource(HTML_TEMPLATE_PATH).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Mail template not found: " + HTML_TEMPLATE_PATH, e);
        }
    }
}
