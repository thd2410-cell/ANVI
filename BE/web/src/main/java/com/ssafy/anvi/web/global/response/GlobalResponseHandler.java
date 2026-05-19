package com.ssafy.anvi.web.global.response;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestControllerAdvice
public class GlobalResponseHandler implements ResponseBodyAdvice<Object> {

    @Override
    public boolean supports(MethodParameter returnType,
                            Class<? extends HttpMessageConverter<?>> converterType) {
        if (SseEmitter.class.isAssignableFrom(returnType.getParameterType())) return false;
        return true;
    }

    @Override
    public Object beforeBodyWrite(Object body,
                                  MethodParameter returnType,
                                  MediaType selectedContentType,
                                  Class<? extends HttpMessageConverter<?>> selectedConverterType,
                                  ServerHttpRequest request,
                                  ServerHttpResponse response) {
        String path = extractPath(request);

        if(isSwaggerPath(path)) return body;
        if(isSseResponse(path, selectedContentType)) return body;
        if(body instanceof ApiResponse<?>) return body;
        if(body instanceof ResponseEntity<?> responseEntity) {
            Object responseBody = responseEntity.getBody();

            if(responseBody instanceof ApiResponse<?>) return body;

            return ResponseEntity
                    .status(responseEntity.getStatusCode())
                    .headers(responseEntity.getHeaders())
                    .body(responseBody == null
                            ? ApiResponse.success(null)
                            : ApiResponse.success(responseBody));
        }
        if(body == null) return ApiResponse.success(null);

        return ApiResponse.success(body);
    }

    // ======== Helper ========
    private String extractPath(ServerHttpRequest request) {
        if(request instanceof ServletServerHttpRequest servletRequest) {
            HttpServletRequest httpServletRequest = servletRequest.getServletRequest();
            return httpServletRequest.getRequestURI();
        }

        return request.getURI().getPath();
    }

    private boolean isSwaggerPath(String path) {
        return path.startsWith("/swagger-ui") || path.startsWith("/v3/api-docs");
    }

    private boolean isSseResponse(String path, MediaType selectedContentType) {
        return path.endsWith("/events")
                || (selectedContentType != null && MediaType.TEXT_EVENT_STREAM.includes(selectedContentType));
    }
}
