package com.ssafy.anvi.app.domain.exam.controller.docs;

import com.ssafy.anvi.app.global.security.jwt.CurrentUser;
import com.ssafy.anvi.app.global.security.jwt.CustomUserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Tag(name = "Exam SSE", description = "시험 실시간 이벤트 구독 API (응시자용)")
@SecurityRequirement(name = "bearerAuth")
public interface ExamSseControllerDocs {

    @Operation(
            summary = "시험 이벤트 구독",
            description = """
                    사전점검 완료 후 응시자 앱이 호출합니다.
                    감독관의 시험 제어 명령을 실시간으로 수신합니다.

                    **재연결 동작:**
                    연결 끊김 시 3초 후 자동 재연결됩니다.
                    CONNECTED 이벤트의 examStatus로 현재 시험 상태를 즉시 파악할 수 있습니다.

                    | 이벤트명 | 발생 시점 | payload |
                    |---------|---------|---------|
                    | CONNECTED | SSE 연결/재연결 직후 | { examId, examStatus } |
                    | EXAM_STARTED | 감독관이 시험 시작 | { type, examId } |
                    | EXAM_COMPLETED | 감독관이 시험 종료 | { type, examId } |
                    | EXAM_CANCELLED | 감독관이 시험 취소 | { type, examId } |
                    """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "SSE 스트림 연결 성공 (Content-Type: text/event-stream)"),
            @ApiResponse(responseCode = "401", description = "인증 필요 (AUTH-001)",
                    content = @Content(mediaType = "application/json", examples =
                    @ExampleObject(value = """
                            {"success":false,"code":"AUTH-001","message":"인증이 필요합니다.","data":null,"errors":null}
                            """)))
    })
    SseEmitter subscribe(
            @CurrentUser CustomUserPrincipal principal,
            @Parameter(description = "시험 ID") @PathVariable Integer examId
    );
}
