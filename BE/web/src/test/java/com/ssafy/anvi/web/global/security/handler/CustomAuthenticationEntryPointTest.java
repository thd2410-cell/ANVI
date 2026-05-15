package com.ssafy.anvi.web.global.security.handler;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.InsufficientAuthenticationException;

class CustomAuthenticationEntryPointTest {

    private final CustomAuthenticationEntryPoint entryPoint = new CustomAuthenticationEntryPoint();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("인증되지 않은 요청은 401과 통일된 실패 응답 구조를 반환한다.")
    void commence_Unauthorized() throws Exception {
        // Given
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        // When
        entryPoint.commence(
                request,
                response,
                new InsufficientAuthenticationException("인증 실패")
        );

        // Then
        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentType()).contains("application/json");

        Map<?, ?> result = objectMapper.readValue(response.getContentAsString(), Map.class);
        assertThat(result.get("success")).isEqualTo(false);
        assertThat(result.get("code")).isEqualTo("AUTH-001");
        assertThat(result.get("message")).isEqualTo("인증이 필요합니다.");
        assertThat(result.get("data")).isNull();
        assertThat(result.get("errors")).isNull();
    }

    @Test
    @DisplayName("응답이 이미 committed 상태면 추가 응답 쓰기 없이 종료한다.")
    void commence_CommittedResponse_NoWrite() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        response.setCommitted(true);

        entryPoint.commence(request, response, new InsufficientAuthenticationException("인증 실패"));

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).isEmpty();
    }
}
