package com.ssafy.anvi.web.global.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {
    // Common
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "COMMON-001", "서버 내부 오류가 발생했습니다."),
    INVALID_INPUT_VALUE(HttpStatus.BAD_REQUEST, "COMMON-002", "잘못된 요청입니다."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "COMMON-003", "허용되지 않은 HTTP 메서드입니다."),

    // Auth
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "AUTH-001", "인증이 필요합니다."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "AUTH-002", "접근 권한이 없습니다."),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "AUTH-003", "이메일 또는 비밀번호가 올바르지 않습니다."),
    TOKEN_EXPIRED(HttpStatus.UNAUTHORIZED, "AUTH-004", "토큰이 만료되었습니다."),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "AUTH-005", "유효하지 않은 Refresh Token입니다."),
    VERIFICATION_COOLDOWN(HttpStatus.TOO_MANY_REQUESTS, "AUTH-006", "인증 코드 재발송은 잠시 후 가능합니다."),
    VERIFICATION_CODE_INVALID(HttpStatus.BAD_REQUEST, "AUTH-007", "인증 코드가 올바르지 않거나 만료되었습니다."),
    PASSWORD_CONFIRM_MISMATCH(HttpStatus.BAD_REQUEST, "AUTH-008", "새 비밀번호 확인이 일치하지 않습니다."),
    MAIL_SEND_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "AUTH-009", "이메일 전송에 실패했습니다."),
    TOKEN_REVOKED(HttpStatus.UNAUTHORIZED, "AUTH-010", "토큰이 무효화되었습니다. 다시 로그인해 주세요."),
    INVALID_TOKEN(HttpStatus.UNAUTHORIZED, "AUTH-011", "유효하지 않은 토큰입니다."),
    INVALID_TOKEN_TYPE(HttpStatus.UNAUTHORIZED, "AUTH-012", "토큰 타입이 올바르지 않습니다."),
    REFRESH_REUSE_DETECTED(HttpStatus.UNAUTHORIZED, "AUTH-013", "재사용된 Refresh Token이 감지되어 모든 세션이 종료되었습니다."),
    RATE_LIMIT_EXCEEDED(HttpStatus.TOO_MANY_REQUESTS, "AUTH-014", "요청이 너무 많습니다. 잠시 후 다시 시도해 주세요."),

    // Proctor
    PROCTOR_NOT_FOUND(HttpStatus.NOT_FOUND, "PROCTOR-001", "해당 감독관을 찾을 수 없습니다."),
    DUPLICATE_EMAIL(HttpStatus.CONFLICT, "PROCTOR-002", "이미 사용 중인 이메일입니다."),
    PASSWORD_MISMATCH(HttpStatus.BAD_REQUEST, "PROCTOR-003", "현재 비밀번호가 일치하지 않습니다."),

    // Exam
    EXAM_NOT_FOUND(HttpStatus.NOT_FOUND, "EXAM-001", "해당 시험을 찾을 수 없습니다."),
    EXAM_ACCESS_DENIED(HttpStatus.FORBIDDEN, "EXAM-002", "해당 시험에 대한 권한이 없습니다."),
    EXAM_INVALID_SCHEDULE(HttpStatus.BAD_REQUEST, "EXAM-003", "시험 시작 시각이 종료 시각보다 이전이어야 합니다."),
    EXAM_INVALID_STATUS_CODE(HttpStatus.BAD_REQUEST, "EXAM-004", "유효하지 않은 시험 상태 코드입니다."),
    EXAM_INVALID_STATUS_TRANSITION(HttpStatus.BAD_REQUEST, "EXAM-005", "허용되지 않은 상태 전이입니다."),
    EXAM_NOT_EDITABLE(HttpStatus.BAD_REQUEST, "EXAM-006", "예정(SCHEDULED) 상태의 시험만 수정/삭제할 수 있습니다."),
    EXAM_INVALID_YEAR_MONTH(HttpStatus.BAD_REQUEST, "EXAM-007", "yearMonth 형식이 올바르지 않습니다."),
    EXAM_INVALID_CURSOR(HttpStatus.BAD_REQUEST, "EXAM-008", "cursor 값이 유효하지 않습니다."),

    // Examinee
    EXAMINEE_NOT_FOUND(HttpStatus.NOT_FOUND, "EXAMINEE-001", "해당 응시자를 찾을 수 없습니다."),
    EXAMINEE_ACCESS_DENIED(HttpStatus.FORBIDDEN, "EXAMINEE-002", "해당 응시자에 대한 권한이 없습니다."),
    EXAMINEE_EXAM_FULL(HttpStatus.BAD_REQUEST, "EXAMINEE-003", "해당 시험의 정원이 가득 찼습니다."),
    EXAMINEE_EXAM_NOT_REGISTRABLE(HttpStatus.BAD_REQUEST, "EXAMINEE-004", "종료/취소된 시험에는 응시자를 등록할 수 없습니다."),
    EXAMINEE_PIN_GENERATION_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "EXAMINEE-005", "PIN 코드 생성에 실패했습니다. 잠시 후 다시 시도해 주세요."),
    EXAMINEE_DUPLICATE_EMAIL(HttpStatus.CONFLICT, "EXAMINEE-006", "해당 시험에 이미 등록된 이메일입니다."),

    // Detection
    DETECTION_NOT_FOUND(HttpStatus.NOT_FOUND, "DETECTION-001", "해당 감지 로그를 찾을 수 없습니다."),
    DETECTION_ACCESS_DENIED(HttpStatus.FORBIDDEN, "DETECTION-002", "해당 감지 로그에 대한 권한이 없습니다."),
    DETECTION_FILTER_REQUIRED(HttpStatus.BAD_REQUEST, "DETECTION-003", "examineeId 또는 examId 중 하나는 필수입니다."),

    // Device
    DEVICE_NOT_FOUND(HttpStatus.NOT_FOUND, "DEVICE-001", "해당 기기를 찾을 수 없습니다."),
    DEVICE_NOT_REGISTERED(HttpStatus.NOT_FOUND, "DEVICE-002", "응시자에게 등록된 기기가 없습니다."),

    // Precheck
    PRECHECK_NOT_PERFORMED(HttpStatus.NOT_FOUND, "PRECHECK-001", "응시자가 아직 사전 점검을 수행하지 않았습니다."),

    // Report
    REPORT_EXAM_NOT_COMPLETED(HttpStatus.CONFLICT, "REPORT-001", "시험이 COMPLETED 상태가 아닙니다."),
    REPORT_NO_EXAMINEES(HttpStatus.BAD_REQUEST, "REPORT-002", "발송 대상 응시자가 없습니다."),

    // Example Domain
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "COMMON-004", "요청한 리소스를 찾을 수 없습니다.");

    private final HttpStatus httpStatus;
    private final String code;
    private final String message;
}
