package com.example.interview_backend.domain.member.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 인증한 코드를 함께 보내야 재설정된다. 이메일만으로는 남의 인증을 가로챌 수 있기 때문 */
public record PasswordResetRequest(
        @NotBlank @Email String email,
        @NotBlank @Pattern(regexp = "\\d{6}", message = "인증 코드는 6자리 숫자입니다.") String code,
        @NotBlank @Size(max = 100) String newPassword
) {
}
