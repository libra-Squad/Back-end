package com.pair.pair_backend.global.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {
    INPUT_INVALID(HttpStatus.BAD_REQUEST, "입력값 누락 또는 형식이 잘못되었습니다."),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "아이디/비밀번호 불일치 또는 접근 불가 계정입니다."),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "유효하지 않은 refresh token입니다."),
    REFRESH_TOKEN_REUSED(HttpStatus.UNAUTHORIZED, "회전 전에 사용된 refresh token이 재사용되었습니다."),
    INVALID_ORIGIN(HttpStatus.FORBIDDEN, "허용되지 않은 요청 출처입니다."),
    RATE_LIMITED(HttpStatus.TOO_MANY_REQUESTS, "요청 제한을 초과했습니다."),
    LOGIN_LOCKED(HttpStatus.TOO_MANY_REQUESTS, "로그인 실패 횟수 또는 속도 제한이 초과되었습니다."),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "인증이 필요합니다."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "요청 권한이 없습니다."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "요청을 완료하지 못했습니다. request_id로 추적합니다."),
    INVALID_PHONE(HttpStatus.BAD_REQUEST, "휴대폰 번호 형식이 올바르지 않습니다."),
    VERIFICATION_ID_MISMATCH(HttpStatus.BAD_REQUEST, "기존 인증 발급 건의 휴대폰 번호가 요청과 일치하지 않습니다."),
    AUTH_REQUIRED(HttpStatus.UNAUTHORIZED, "계정 전화번호 변경은 로그인이 필요합니다."),
    VERIFICATION_OWNER_MISMATCH(HttpStatus.FORBIDDEN, "인증 발급 건의 목적 또는 소유자가 요청과 일치하지 않습니다."),
    VERIFICATION_CODE_INVALID(HttpStatus.BAD_REQUEST, "인증번호가 일치하지 않습니다."),
    VERIFICATION_CODE_EXPIRED(HttpStatus.GONE, "인증번호가 만료되었습니다."),
    VERIFICATION_ALREADY_CONFIRMED(HttpStatus.CONFLICT, "이미 확인한 인증번호입니다."),
    VERIFICATION_RATE_LIMITED(HttpStatus.TOO_MANY_REQUESTS, "재전송 대기시간 또는 인증번호 발급 제한을 초과했습니다."),
    SMS_DELIVERY_FAILED(HttpStatus.BAD_GATEWAY, "인증번호 문자 발송에 실패했습니다."),
    PHONE_VERIFICATION_MISMATCH(HttpStatus.BAD_REQUEST, "인증한 번호와 가입 번호가 일치하지 않습니다."),
    LOGIN_ID_ALREADY_EXISTS(HttpStatus.CONFLICT, "이미 사용 중인 로그인 아이디입니다."),
    EMAIL_ALREADY_EXISTS(HttpStatus.CONFLICT, "이미 사용 중인 이메일입니다."),
    PHONE_ALREADY_EXISTS(HttpStatus.CONFLICT, "이미 사용 중인 휴대폰 번호입니다."),
    PHONE_VERIFICATION_TOKEN_EXPIRED(HttpStatus.GONE, "만료되었거나 사용할 수 없는 휴대폰 인증 토큰입니다.");

    private final HttpStatus status;
    private final String message;

}
