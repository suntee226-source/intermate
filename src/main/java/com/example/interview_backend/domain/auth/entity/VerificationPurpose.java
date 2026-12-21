package com.example.interview_backend.domain.auth.entity;

/** 이메일 인증 코드를 어디에 쓰는지. 목적이 다르면 서로의 인증으로 쓸 수 없다 */
public enum VerificationPurpose {
    SIGNUP,
    PASSWORD_RESET
}
