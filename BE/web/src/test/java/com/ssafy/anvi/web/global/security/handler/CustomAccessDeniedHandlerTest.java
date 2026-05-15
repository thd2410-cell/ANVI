package com.ssafy.anvi.web.global.security.handler;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;

class CustomAccessDeniedHandlerTest {

    private final CustomAccessDeniedHandler handler = new CustomAccessDeniedHandler();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("권한이 없는 요청은 403과 통일된 실패 응답 구조를 반환한다.")
    void handle_Forbidden() throws Exception {
        // Given
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        // When
        handler.handle(
                request,
                response,
                new AccessDeniedException("인가 실패")
        );

        // Then
        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentType()).contains("application/json");

        Map<?, ?> result = objectMapper.readValue(response.getContentAsString(), Map.class);
        assertThat(result.get("success")).isEqualTo(false);
        assertThat(result.get("code")).isEqualTo("AUTH-002");
        assertThat(result.get("message")).isEqualTo("접근 권한이 없습니다.");
        assertThat(result.get("data")).isNull();
        assertThat(result.get("errors")).isNull();
    }

    @Test
    @DisplayName("응답이 이미 committed 상태면 추가 응답 쓰기 없이 종료한다.")
    void handle_CommittedResponse_NoWrite() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        response.setCommitted(true);

        handler.handle(request, response, new AccessDeniedException("인가 실패"));

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).isEmpty();
    }
}
