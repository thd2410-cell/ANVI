package com.ssafy.anvi.web.global.exception;

import com.ssafy.anvi.web.global.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    protected ResponseEntity<ApiResponse<Void>> handleBusinessException(BusinessException e) {
        ErrorCode errorCode = e.getErrorCode();
        return fail(errorCode, e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    protected ResponseEntity<ApiResponse<Void>> handleMethodArgumentNotValidException(MethodArgumentNotValidException e) {
        List<ApiResponse.FieldErrorDetail> errors = e.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(this::toFieldErrorDetail)
                .toList();

        return fail(ErrorCode.INVALID_INPUT_VALUE, ErrorCode.INVALID_INPUT_VALUE.getMessage(), errors);
    }

    /**
     * `@Validated` 기반 메서드 파라미터(@RequestParam, @PathVariable) 검증 실패.
     * MethodArgumentNotValidException 과 별도 — 그건 `@Valid @RequestBody` 전용이다.
     */
    @ExceptionHandler(ConstraintViolationException.class)
    protected ResponseEntity<ApiResponse<Void>> handleConstraintViolationException(ConstraintViolationException e) {
        List<ApiResponse.FieldErrorDetail> errors = e.getConstraintViolations()
                .stream()
                .map(this::toFieldErrorDetail)
                .toList();

        return fail(ErrorCode.INVALID_INPUT_VALUE, ErrorCode.INVALID_INPUT_VALUE.getMessage(), errors);
    }

    @ExceptionHandler(AuthenticationException.class)
    protected ResponseEntity<ApiResponse<Void>> handleAuthenticationException(AuthenticationException e) {
        return fail(ErrorCode.UNAUTHORIZED, ErrorCode.UNAUTHORIZED.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    protected ResponseEntity<ApiResponse<Void>> handleAccessDeniedException(AccessDeniedException e) {
        return fail(ErrorCode.FORBIDDEN, ErrorCode.FORBIDDEN.getMessage());
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    protected ResponseEntity<ApiResponse<Void>> handleMethodNotSupportedException(HttpRequestMethodNotSupportedException e) {
        return fail(ErrorCode.METHOD_NOT_ALLOWED, ErrorCode.METHOD_NOT_ALLOWED.getMessage());
    }

    @ExceptionHandler(Exception.class)
    protected ResponseEntity<ApiResponse<Void>> handleException(Exception e) {
        return fail(ErrorCode.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_SERVER_ERROR.getMessage());
    }

    // ==================================================================== helpers
    private ResponseEntity<ApiResponse<Void>> fail(ErrorCode errorCode, String message) {
        if (shouldReturnBodylessError()) {
            return bodyless(errorCode.getHttpStatus());
        }

        return ResponseEntity
                .status(errorCode.getHttpStatus())
                .body(ApiResponse.fail(errorCode.getCode(), message));
    }

    private ResponseEntity<ApiResponse<Void>> fail(ErrorCode errorCode,
                                                  String message,
                                                  List<ApiResponse.FieldErrorDetail> errors) {
        if (shouldReturnBodylessError()) {
            return bodyless(errorCode.getHttpStatus());
        }

        return ResponseEntity
                .status(errorCode.getHttpStatus())
                .body(ApiResponse.fail(errorCode.getCode(), message, errors));
    }

    private ResponseEntity<ApiResponse<Void>> bodyless(HttpStatus status) {
        return ResponseEntity.status(status).<ApiResponse<Void>>build();
    }

    private boolean shouldReturnBodylessError() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
            return false;
        }

        HttpServletRequest request = attributes.getRequest();
        HttpServletResponse response = attributes.getResponse();

        return isCommitted(response)
                || isEventStreamResponse(response)
                || isEventStreamRequest(request)
                || isSseEndpoint(request);
    }

    private boolean isCommitted(HttpServletResponse response) {
        return response != null && response.isCommitted();
    }

    private boolean isEventStreamResponse(HttpServletResponse response) {
        if (response == null) return false;
        String contentType = response.getContentType();
        return contentType != null && contentType.startsWith(MediaType.TEXT_EVENT_STREAM_VALUE);
    }

    private boolean isEventStreamRequest(HttpServletRequest request) {
        if (request == null) return false;
        String accept = request.getHeader(HttpHeaders.ACCEPT);
        return accept != null && accept.contains(MediaType.TEXT_EVENT_STREAM_VALUE);
    }

    private boolean isSseEndpoint(HttpServletRequest request) {
        if (request == null) return false;
        String uri = request.getRequestURI();
        return uri != null && uri.endsWith("/events");
    }

    private ApiResponse.FieldErrorDetail toFieldErrorDetail(FieldError fieldError) {
        return new ApiResponse.FieldErrorDetail(
                fieldError.getField(),
                fieldError.getRejectedValue(),
                fieldError.getDefaultMessage()
        );
    }

    /**
     * ConstraintViolation의 propertyPath는 "list.page" 형태이므로 마지막 노드만 떼서 필드명으로 사용.
     */
    private ApiResponse.FieldErrorDetail toFieldErrorDetail(ConstraintViolation<?> violation) {
        String field = "";
        for (Path.Node node : violation.getPropertyPath()) {
            field = node.getName();
        }
        return new ApiResponse.FieldErrorDetail(
                field,
                violation.getInvalidValue(),
                violation.getMessage()
        );
    }
}
