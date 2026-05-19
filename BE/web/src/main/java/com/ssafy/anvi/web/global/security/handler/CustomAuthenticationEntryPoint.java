package com.ssafy.anvi.web.global.security.handler;

import com.ssafy.anvi.web.global.exception.ErrorCode;
import com.ssafy.anvi.web.global.response.ApiResponse;
import com.ssafy.anvi.web.global.security.jwt.JwtAuthenticationFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

// 인증 실패시, 401 응답
@Slf4j
@Component
public class CustomAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException
    ) throws IOException {
        if (response.isCommitted()) {
            return;
        }

        // JwtAuthenticationFilter가 세부 사유(만료/위조/타입오류/version 불일치)를 attribute로 전달.
        // attribute 없으면 일반 미인증 (UNAUTHORIZED).
        Object attr = request.getAttribute(JwtAuthenticationFilter.AUTH_ERROR_ATTRIBUTE);
        ErrorCode errorCode = (attr instanceof ErrorCode ec) ? ec : ErrorCode.UNAUTHORIZED;

        log.debug("auth entry-point uri={} code={} cause={}",
                request.getRequestURI(), errorCode.getCode(), authException.getMessage());

        response.setStatus(errorCode.getHttpStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        objectMapper.writeValue(
                response.getWriter(),
                ApiResponse.fail(errorCode.getCode(), errorCode.getMessage())
        );
    }
}
