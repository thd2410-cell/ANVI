package com.ssafy.anvi.web.global.exception;

import static org.assertj.core.api.Assertions.assertThat;

import com.ssafy.anvi.web.global.response.ApiResponse;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler exceptionHandler = new GlobalExceptionHandler();

    @Test
    @DisplayName("BusinessException이 발생하면 해당 에러코드와 메시지로 응답한다.")
    void handleBusinessException() {
        // Given
        BusinessException exception = new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);

        // When
        ResponseEntity<ApiResponse<Void>> response =
                exceptionHandler.handleBusinessException(exception);

        // Then
        assertThat(response.getStatusCode().value()).isEqualTo(404);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().success()).isFalse();
        assertThat(response.getBody().code()).isEqualTo("COMMON-004");
        assertThat(response.getBody().message()).isEqualTo("요청한 리소스를 찾을 수 없습니다.");
        assertThat(response.getBody().data()).isNull();
        assertThat(response.getBody().errors()).isNull();
    }

    @Test
    @DisplayName("Validation 예외가 발생하면 필드 에러 목록과 함께 응답한다.")
    void handleMethodArgumentNotValidException() {
        // Given
        TestRequest target = new TestRequest("");
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(target, "testRequest");
        bindingResult.addError(
                new FieldError("testRequest", "title", "", false, null, null, "시험명은 필수입니다.")
        );

        MethodArgumentNotValidException exception =
                new MethodArgumentNotValidException(null, bindingResult);

        // When
        ResponseEntity<ApiResponse<Void>> response =
                exceptionHandler.handleMethodArgumentNotValidException(exception);

        // Then
        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().success()).isFalse();
        assertThat(response.getBody().code()).isEqualTo("COMMON-002");
        assertThat(response.getBody().message()).isEqualTo("잘못된 요청입니다.");
        assertThat(response.getBody().data()).isNull();
        assertThat(response.getBody().errors()).hasSize(1);
        assertThat(response.getBody().errors().get(0).field()).isEqualTo("title");
        assertThat(response.getBody().errors().get(0).reason()).isEqualTo("시험명은 필수입니다.");
    }

    @Test
    @DisplayName("AuthenticationException이 발생하면 401 응답을 반환한다.")
    void handleAuthenticationException() {
        // Given
        InsufficientAuthenticationException exception =
                new InsufficientAuthenticationException("인증 필요");

        // When
        ResponseEntity<ApiResponse<Void>> response =
                exceptionHandler.handleAuthenticationException(exception);

        // Then
        assertThat(response.getStatusCode().value()).isEqualTo(401);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().success()).isFalse();
        assertThat(response.getBody().code()).isEqualTo("AUTH-001");
        assertThat(response.getBody().message()).isEqualTo("인증이 필요합니다.");
    }

    @Test
    @DisplayName("AccessDeniedException이 발생하면 403 응답을 반환한다.")
    void handleAccessDeniedException() {
        // Given
        AccessDeniedException exception = new AccessDeniedException("접근 불가");

        // When
        ResponseEntity<ApiResponse<Void>> response =
                exceptionHandler.handleAccessDeniedException(exception);

        // Then
        assertThat(response.getStatusCode().value()).isEqualTo(403);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().success()).isFalse();
        assertThat(response.getBody().code()).isEqualTo("AUTH-002");
        assertThat(response.getBody().message()).isEqualTo("접근 권한이 없습니다.");
    }

    @Test
    @DisplayName("허용되지 않은 HTTP 메서드 요청은 405 응답을 반환한다.")
    void handleMethodNotSupportedException() {
        // Given
        HttpRequestMethodNotSupportedException exception =
                new HttpRequestMethodNotSupportedException("POST", List.of("GET"));

        // When
        ResponseEntity<ApiResponse<Void>> response =
                exceptionHandler.handleMethodNotSupportedException(exception);

        // Then
        assertThat(response.getStatusCode().value()).isEqualTo(405);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().success()).isFalse();
        assertThat(response.getBody().code()).isEqualTo("COMMON-003");
        assertThat(response.getBody().message()).isEqualTo("허용되지 않은 HTTP 메서드입니다.");
    }

    @Test
    @DisplayName("예상치 못한 예외는 500 응답을 반환한다.")
    void handleException() {
        // Given
        Exception exception = new RuntimeException("알 수 없는 오류");

        // When
        ResponseEntity<ApiResponse<Void>> response =
                exceptionHandler.handleException(exception);

        // Then
        assertThat(response.getStatusCode().value()).isEqualTo(500);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().success()).isFalse();
        assertThat(response.getBody().code()).isEqualTo("COMMON-001");
        assertThat(response.getBody().message()).isEqualTo("서버 내부 오류가 발생했습니다.");
    }

    @Test
    @DisplayName("SSE 요청에서 예외가 발생하면 text/event-stream 응답에 JSON body를 쓰지 않는다.")
    void handleBusinessException_SseRequest_ReturnsBodylessResponse() {
        // Given
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/web/exam/1/events");
        request.addHeader("Accept", "text/event-stream");
        bindRequestContext(request, new MockHttpServletResponse());

        try {
            BusinessException exception = new BusinessException(ErrorCode.EXAM_NOT_FOUND);

            // When
            ResponseEntity<ApiResponse<Void>> response =
                    exceptionHandler.handleBusinessException(exception);

            // Then
            assertThat(response.getStatusCode().value()).isEqualTo(404);
            assertThat(response.getBody()).isNull();
        } finally {
            RequestContextHolder.resetRequestAttributes();
        }
    }

    @Test
    @DisplayName("committed 응답에서 예외가 발생하면 JSON body를 쓰지 않는다.")
    void handleException_CommittedResponse_ReturnsBodylessResponse() {
        // Given
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/web/exam/1/events");
        MockHttpServletResponse response = new MockHttpServletResponse();
        response.setCommitted(true);
        bindRequestContext(request, response);

        try {
            Exception exception = new RuntimeException("SSE write failed");

            // When
            ResponseEntity<ApiResponse<Void>> result = exceptionHandler.handleException(exception);

            // Then
            assertThat(result.getStatusCode().value()).isEqualTo(500);
            assertThat(result.getBody()).isNull();
        } finally {
            RequestContextHolder.resetRequestAttributes();
        }
    }

    private static void bindRequestContext(MockHttpServletRequest request, MockHttpServletResponse response) {
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request, response));
    }

    private record TestRequest(String title) {
    }
}
