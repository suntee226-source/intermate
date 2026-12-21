package com.example.interview_backend.common.error;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
@AllArgsConstructor
public enum ErrorCode {

    // 공통
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "요청 값이 올바르지 않습니다."),
    MALFORMED_REQUEST_BODY(HttpStatus.BAD_REQUEST, "요청 본문 형식이 올바르지 않습니다."),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "요청한 경로를 찾을 수 없습니다."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 HTTP 메서드입니다."),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 내부 오류가 발생했습니다."),

    // 인증·인가
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다."),
    EXPIRED_TOKEN(HttpStatus.UNAUTHORIZED, "인증이 만료되었습니다."),
    INVALID_TOKEN(HttpStatus.UNAUTHORIZED, "유효하지 않은 인증 정보입니다."),
    SESSION_EXPIRED(HttpStatus.UNAUTHORIZED, "로그인 세션이 만료되었습니다. 다시 로그인해주세요."),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "로그인 정보가 없거나 올바르지 않습니다. 다시 로그인해주세요."),
    REFRESH_TOKEN_REUSED(HttpStatus.UNAUTHORIZED, "보안을 위해 로그아웃되었습니다. 다시 로그인해주세요."),
    ACCESS_DENIED(HttpStatus.FORBIDDEN, "접근 권한이 없습니다."),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 올바르지 않습니다."),
    LOGIN_TOO_MANY_ATTEMPTS(HttpStatus.TOO_MANY_REQUESTS, "로그인 시도가 너무 많습니다. 잠시 후 다시 시도해주세요."),
    SUSPENDED_MEMBER(HttpStatus.FORBIDDEN, "이용이 정지된 계정입니다."),
    WITHDRAWN_MEMBER(HttpStatus.FORBIDDEN, "탈퇴한 계정입니다."),

    // 이메일 인증
    VERIFICATION_CODE_NOT_FOUND(HttpStatus.BAD_REQUEST, "해당 이메일에 생성된 코드가 없습니다"),
    VERIFICATION_CODE_EXPIRED(HttpStatus.BAD_REQUEST, "인증 코드가 만료되었습니다. 코드를 다시 요청해주세요."),
    VERIFICATION_ATTEMPTS_EXCEEDED(HttpStatus.TOO_MANY_REQUESTS, "인증 시도 횟수를 초과했습니다. 코드를 다시 요청해주세요."),
    VERIFICATION_CODE_MISMATCH(HttpStatus.BAD_REQUEST, "인증 코드가 일치하지 않습니다."),
    EMAIL_SEND_FAILED(HttpStatus.SERVICE_UNAVAILABLE, "인증 메일 발송에 실패했습니다. 잠시 후 다시 시도해주세요."),
    EMAIL_NOT_VERIFIED(HttpStatus.BAD_REQUEST, "인증된 이메일이 아닙니다."),
    EMAIL_SEND_TOO_FREQUENT(HttpStatus.TOO_MANY_REQUESTS, "인증 메일 발송 요청이 잦습니다. 잠시 후 다시 시도해주세요."),

    // 회원
    MEMBER_NOT_FOUND(HttpStatus.NOT_FOUND, "유저를 찾을 수 없습니다."),
    DUPLICATE_EMAIL(HttpStatus.CONFLICT, "이미 가입된 이메일입니다."),
    RESERVED_NICKNAME(HttpStatus.BAD_REQUEST, "사용할 수 없는 닉네임입니다."),
    NICKNAME_TAG_EXHAUSTED(HttpStatus.CONFLICT, "이 닉네임을 쓰는 회원이 너무 많습니다. 다른 닉네임을 사용해 주세요."),
    INVALID_PASSWORD_FORMAT(HttpStatus.BAD_REQUEST, "비밀번호는 영문·숫자·특수문자를 모두 포함한 8~20자여야 합니다."),
    PASSWORD_NOT_SET(HttpStatus.BAD_REQUEST, "소셜 로그인 계정은 비밀번호를 변경할 수 없습니다."),
    INVALID_CURRENT_PASSWORD(HttpStatus.BAD_REQUEST, "현재 비밀번호가 올바르지 않습니다."),
    SAME_AS_CURRENT_PASSWORD(HttpStatus.BAD_REQUEST, "현재 비밀번호와 다른 비밀번호를 입력해주세요."),

    // AI
    AI_NOT_CONFIGURED(HttpStatus.SERVICE_UNAVAILABLE, "AI 기능이 설정되지 않았습니다. 관리자에게 문의해주세요."),
    AI_REQUEST_FAILED(HttpStatus.SERVICE_UNAVAILABLE, "AI 응답을 받지 못했습니다. 잠시 후 다시 시도해주세요."),
    AI_EMPTY_RESPONSE(HttpStatus.BAD_GATEWAY, "AI 응답이 비어 있습니다. 잠시 후 다시 시도해주세요."),
    AI_INVALID_RESPONSE(HttpStatus.BAD_GATEWAY, "AI 채점 결과를 처리하지 못했습니다. 잠시 후 다시 시도해주세요."),

    // 면접
    CATEGORY_NOT_FOUND(HttpStatus.NOT_FOUND, "카테고리를 찾을 수 없습니다."),
    NOT_ENOUGH_QUESTIONS(HttpStatus.CONFLICT, "선택한 카테고리와 난이도에 출제할 질문이 부족합니다."),
    SESSION_NOT_FOUND(HttpStatus.NOT_FOUND, "면접을 찾을 수 없습니다."),
    SESSION_NOT_IN_PROGRESS(HttpStatus.CONFLICT, "진행 중인 면접이 아닙니다."),
    ACTIVE_SESSION_EXISTS(HttpStatus.CONFLICT, "이미 진행 중인 면접이 있습니다. 진행 중인 면접을 끝낸 뒤 새로 시작해주세요."),
    SESSION_NOT_COMPLETED(HttpStatus.CONFLICT, "채점까지 끝난 면접만 다시 볼 수 있습니다."),
    NO_RETRY_QUESTIONS(HttpStatus.CONFLICT, "이 면접의 질문이 모두 출제 중단되어 다시 볼 수 없습니다."),
    COMPARE_CATEGORY_MISMATCH(HttpStatus.BAD_REQUEST, "같은 카테고리의 면접끼리만 비교할 수 있습니다."),
    GRADING_NOT_FINISHED(HttpStatus.CONFLICT, "아직 채점이 끝나지 않은 답변이 있습니다."),
    ANSWER_ALREADY_SUBMITTED(HttpStatus.CONFLICT, "이미 제출된 답변입니다."),
    ANSWER_NOT_FOUND(HttpStatus.NOT_FOUND, "답변을 찾을 수 없습니다."),

    // 게시판
    BOARD_NOT_FOUND(HttpStatus.NOT_FOUND, "게시글을 찾을 수 없습니다."),
    COMMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "댓글을 찾을 수 없습니다."),

    // 질문 건의
    QUESTION_SUBMISSION_NOT_FOUND(HttpStatus.NOT_FOUND, "질문 건의를 찾을 수 없습니다."),
    QUESTION_SUBMISSION_ALREADY_REVIEWED(HttpStatus.CONFLICT, "이미 처리된 질문 건의입니다."),
    INVALID_QUESTION_CRITERIA(HttpStatus.BAD_REQUEST, "채점 기준이 올바르지 않습니다.");

    private final HttpStatus status;
    private final String defaultMessage;
}
