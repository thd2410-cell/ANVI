package com.ssafy.anvi.app.global.exception;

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
    AUTH_REQUIRED(HttpStatus.UNAUTHORIZED, "AUTH-001", "인증이 필요합니다."),
    AUTH_FORBIDDEN(HttpStatus.FORBIDDEN, "AUTH-002", "접근 권한이 없습니다."),

    // Exam
    EXAM_NOT_FOUND(HttpStatus.NOT_FOUND, "EXAM-001", "해당 시험을 찾을 수 없습니다."),
    EXAM_CANCELLED(HttpStatus.FORBIDDEN, "EXAM-002", "취소된 시험입니다."),
    EXAM_NOT_ADMITTED(HttpStatus.FORBIDDEN, "EXAM-003", "아직 입장 허용 시간이 되지 않았습니다."),
    EXAM_ENDED(HttpStatus.FORBIDDEN, "EXAM-004", "이미 종료된 시험입니다."),
    EXAM_CAPACITY_EXCEEDED(HttpStatus.CONFLICT, "EXAM-005", "최대 응시자 수를 초과하였습니다, 관리자에게 문의해주세요."),

    // Examinee
    EXAMINEE_NOT_FOUND(HttpStatus.UNAUTHORIZED, "EXAMINEE-001", "PIN 코드가 올바르지 않습니다."),
    EXAMINEE_TOKEN_INVALID(HttpStatus.UNAUTHORIZED, "EXAMINEE-002", "토큰이 만료되었거나 유효하지 않습니다."),
    EXAMINEE_INVALID_STATUS_CODE(HttpStatus.BAD_REQUEST, "EXAMINEE-003", "허용되지 않은 응시자 상태 코드입니다."),
    EXAMINEE_INVALID_STATUS_TRANSITION(HttpStatus.CONFLICT, "EXAMINEE-004", "허용되지 않는 기기 상태 전이입니다."),

    // Precheck
    PRECHECK_NOT_FOUND(HttpStatus.NOT_FOUND, "PRECHECK-001", "사전 점검 결과가 존재하지 않습니다."),

    // Detection
    DETECTION_NOT_FOUND(HttpStatus.NOT_FOUND, "DETECTION-001", "해당 감지 로그가 존재하지 않습니다."),
    DETECTION_INVALID_IMAGE(HttpStatus.BAD_REQUEST, "DETECTION-002", "지원하지 않는 이미지 형식입니다."),
    DETECTION_IMAGE_TOO_LARGE(HttpStatus.BAD_REQUEST, "DETECTION-003", "이미지 파일의 크기가 너무 큽니다."),
    DETECTION_S3_UPLOAD_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "DETECTION-004", "이미지 업로드에 실패하였습니다."),
    DETECTION_INVALID_STATUS_CODE(HttpStatus.BAD_REQUEST, "DETECTION-005", "허용되지 않는 감지 상태 코드입니다."),

    // Device
    DEVICE_NOT_FOUND(HttpStatus.NOT_FOUND, "DEVICE-001", "해당 기기를 찾을 수 없습니다."),
    DEVICE_INVALID_AI_RESOURCE(HttpStatus.BAD_REQUEST, "DEVICE-002", "AI 추론 자원 값이 올바르지 않습니다."),
    DEVICE_INVALID_STATUS_CODE(HttpStatus.BAD_REQUEST, "DEVICE-003", "허용되지 않는 기기 상태 코드입니다."),
    DEVICE_INVALID_STATUS_TRANSITION(HttpStatus.CONFLICT, "DEVICE-004", "허용되지 않는 기기 상태 전이입니다."),

    // Example Domain
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "COMMON-004", "요청한 리소스를 찾을 수 없습니다.");

    private final HttpStatus httpStatus;
    private final String code;
    private final String message;
}
