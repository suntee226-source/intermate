package com.example.interview_backend.domain.auth.mail;

import com.example.interview_backend.domain.auth.entity.VerificationPurpose;

public interface VerificationMailSender {

    void sendVerificationCode(String to, String code, VerificationPurpose purpose);
}
