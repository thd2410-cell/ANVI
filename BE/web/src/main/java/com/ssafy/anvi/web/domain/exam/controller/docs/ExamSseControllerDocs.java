package com.ssafy.anvi.web.domain.exam.controller.docs;

import com.ssafy.anvi.web.global.security.principal.CustomUserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Tag(name = "시험 실시간 이벤트 API", description = "감독관용 SSE 스트리밍 API")
public interface ExamSseControllerDocs {

    @Operation(
            summary = "시험 실시간 이벤트 구독",
            description = """
                    감독관이 특정 시험의 실시간 이벤트를 SSE(Server-Sent Events) 스트림으로 구독합니다.
                    Content-Type: text/event-stream — 브라우저의 EventSource 또는 동등 클라이언트로 연결.

                    | 이벤트명 | 발생 시점 |
                    |---------|---------|
                    | CONNECTED | SSE 연결 직후 (연결 확인용) |
                    | EXAMINEE_CONNECTED | 응시자 기기 등록 완료 |
                    | EXAMINEE_DISCONNECTED | 응시자 앱 종료 또는 Heartbeat 60초 타임아웃 |
                    | EXAMINEE_PAUSED | 응시자 앱 백그라운드 전환 (부정행위 가능성) |
                    | DETECTION_ALERT | 온디바이스 AI 부정행위 감지 |

                    **페이로드 표준** — 모든 이벤트는 payload에 `type` 필드를 포함 (event name과 동일):
                    ```
                    { "type": "EXAMINEE_DISCONNECTED", "examId": 7, "deviceId": 42 }
                    ```

                    **운영 노트**
                    - 브라우저 표준 `EventSource`는 Authorization 헤더 미지원 — `EventSourcePolyfill` 등 헤더 전달 가능한 클라이언트 필요.
                    - 서버는 25초마다 SSE comment 라인(`: ping`)을 송신해 프록시/LB 의 유휴 타임아웃을 방지.
                    - 연결은 10분 후 서버 측에서 종료 — 클라이언트는 자동 재연결 처리 필요.
                    """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "SSE 스트림 연결 성공 (Content-Type: text/event-stream)"),
            @ApiResponse(responseCode = "401",
                    description = "AUTH-001: 인증 필요 / AUTH-004: 토큰 만료 / AUTH-010: 토큰 무효화 / AUTH-011: 유효하지 않은 토큰 / AUTH-012: 토큰 타입 불일치"),
            @ApiResponse(responseCode = "404",
                    description = "EXAM-001: 해당 시험을 찾을 수 없음 (타 감독관의 시험 구독 시도 포함 — 정보 노출 방지)")
    })
    SseEmitter subscribe(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            @Parameter(description = "시험 ID") Integer examId
    );
}
