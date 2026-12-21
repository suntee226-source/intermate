package com.example.interview_backend.domain.auth.service;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/** 6자리 숫자 인증 코드 생성기. 테스트에서 고정 코드를 주입할 수 있도록 별도 빈으로 분리한다. */
@Component
public class VerificationCodeGenerator {

    private static final int CODE_LENGTH = 6;
    private static final int BOUND = (int) Math.pow(10, CODE_LENGTH); // 1_000_000
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    /** 000000 ~ 999999. 앞자리 0도 허용해 경우의 수를 100만 개로 유지한다. */
    public String generate() {
        // String.format("%06d") 는 기본 Locale 을 따라 아랍어 등 일부 Locale 에서 ASCII 가 아닌 숫자를 만든다.
        String digits = Integer.toString(SECURE_RANDOM.nextInt(BOUND));
        return "0".repeat(CODE_LENGTH - digits.length()) + digits;
    }
}
