package com.example.interview_backend.domain.auth.mail;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.domain.auth.entity.VerificationPurpose;
import com.example.interview_backend.security.email.EmailVerificationProperties;
import jakarta.mail.BodyPart;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SmtpVerificationMailSenderTest {

    private static final String FROM = "intermate.noreply@gmail.com";
    private static final EmailVerificationProperties PROPERTIES = new EmailVerificationProperties(
            Duration.ofMinutes(5), Duration.ofSeconds(60), 5, Duration.ofMinutes(30));

    @Test
    void 텍스트와_HTML_본문을_함께_담고_발신자_이름을_붙여_보낸다() throws Exception {
        CapturingMailSender mailSender = new CapturingMailSender();
        SmtpVerificationMailSender sender = new SmtpVerificationMailSender(mailSender, PROPERTIES, FROM);

        sender.sendVerificationCode("user@example.com", "482913", VerificationPurpose.SIGNUP);

        assertThat(mailSender.sent).hasSize(1);
        MimeMessage message = mailSender.sent.getFirst();

        InternetAddress from = (InternetAddress) message.getFrom()[0];
        assertThat(from.getAddress()).isEqualTo(FROM);
        assertThat(from.getPersonal()).isEqualTo(SmtpVerificationMailSender.SENDER_NAME);
        assertThat(message.getAllRecipients()).extracting(Object::toString).containsExactly("user@example.com");
        assertThat(message.getSubject()).isEqualTo(SmtpVerificationMailSender.SIGNUP_SUBJECT);

        Map<String, String> bodies = new HashMap<>();
        collectBodies(message, bodies);

        assertThat(bodies.get("text/plain"))
                .contains("인증 코드: 482913")
                .contains("5분 안에");
        assertThat(bodies.get("text/html"))
                .contains("482913")
                .contains("5분")
                .contains("회원가입 화면에")
                .doesNotContain("{{");
    }

    @Test
    void 비밀번호_재설정_메일은_제목과_안내_문구가_다르다() throws Exception {
        CapturingMailSender mailSender = new CapturingMailSender();
        SmtpVerificationMailSender sender = new SmtpVerificationMailSender(mailSender, PROPERTIES, FROM);

        sender.sendVerificationCode("user@example.com", "482913", VerificationPurpose.PASSWORD_RESET);

        MimeMessage message = mailSender.sent.getFirst();
        assertThat(message.getSubject()).isEqualTo(SmtpVerificationMailSender.PASSWORD_RESET_SUBJECT);

        Map<String, String> bodies = new HashMap<>();
        collectBodies(message, bodies);
        assertThat(bodies.get("text/plain")).contains("비밀번호 재설정 화면에");
        assertThat(bodies.get("text/html"))
                .contains("비밀번호 재설정 코드")
                .contains("비밀번호 재설정 화면에")
                .doesNotContain("회원가입", "{{");
    }

    @Test
    void 메일_발송에_실패하면_EMAIL_SEND_FAILED() {
        CapturingMailSender mailSender = new CapturingMailSender();
        mailSender.failure = new MailSendException("smtp down");
        SmtpVerificationMailSender sender = new SmtpVerificationMailSender(mailSender, PROPERTIES, FROM);

        assertThatThrownBy(() -> sender.sendVerificationCode("user@example.com", "482913", VerificationPurpose.SIGNUP))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.EMAIL_SEND_FAILED);
    }

    /** multipart 를 따라 내려가며 content-type 별 본문을 모은다 */
    private static void collectBodies(Part part, Map<String, String> bodies) throws Exception {
        if (part.isMimeType("multipart/*")) {
            Multipart multipart = (Multipart) part.getContent();
            for (int i = 0; i < multipart.getCount(); i++) {
                BodyPart child = multipart.getBodyPart(i);
                collectBodies(child, bodies);
            }
        } else if (part.isMimeType("text/plain")) {
            bodies.put("text/plain", (String) part.getContent());
        } else if (part.isMimeType("text/html")) {
            bodies.put("text/html", (String) part.getContent());
        }
    }

    /** SMTP 에 접속하지 않고 완성된 메시지만 잡아 둔다 */
    private static class CapturingMailSender extends JavaMailSenderImpl {
        final List<MimeMessage> sent = new ArrayList<>();
        MailSendException failure;

        @Override
        protected void doSend(MimeMessage[] mimeMessages, Object[] originalMessages) {
            if (failure != null) {
                throw failure;
            }
            for (MimeMessage message : mimeMessages) {
                try {
                    message.saveChanges();
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
                sent.add(message);
            }
        }
    }
}
