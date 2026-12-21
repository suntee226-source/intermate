package com.example.interview_backend.common.error;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * 모든 에러 응답의 공통 형식.
 *
 * code 는 프론트가 분기에 쓰는 값 (예: EXPIRED_TOKEN → 토큰 재발급 시도, INVALID_TOKEN → 로그인 화면).
 * message 는 화면 표시용이라 바뀔 수 있으므로 분기에 쓰지 않는다.
 */
@Getter
@AllArgsConstructor
public class ErrorResponse {
    private int status;
    private String code;
    private String message;
    private LocalDateTime timeStamp;

    public static ErrorResponse of(ErrorCode errorCode) {
        return of(errorCode, errorCode.getDefaultMessage());
    }

    public static ErrorResponse of(ErrorCode errorCode, String message) {
        return new ErrorResponse(errorCode.getStatus().value(), errorCode.name(), message, LocalDateTime.now());
    }
}
