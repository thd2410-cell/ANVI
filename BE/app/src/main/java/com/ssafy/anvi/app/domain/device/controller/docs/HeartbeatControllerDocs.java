package com.ssafy.anvi.app.domain.device.controller.docs;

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

@Tag(name = "Heartbeat", description = "기기 생존 신호 API")
@SecurityRequirement(name = "bearerAuth")
public interface HeartbeatControllerDocs {

    @Operation(
            summary = "Heartbeat 전송",
            description = "앱이 30초마다 서버에 생존 신호를 전송합니다. Redis TTL 60초가 갱신되며, 60초 이상 수신되지 않으면 Redis Keyspace Notification으로 자동 DISCONNECTED 처리됩니다."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Heartbeat 수신 성공"),
            @ApiResponse(responseCode = "403", description = "본인 기기가 아님 (AUTH-002)",
                    content = @Content(mediaType = "application/json", examples =
                    @ExampleObject(value = """
                            {"success":false,"code":"AUTH-002","message":"접근 권한이 없습니다.","data":null,"errors":null}
                            """))),
            @ApiResponse(responseCode = "404", description = "기기 없음 (DEVICE-001)",
                    content = @Content(mediaType = "application/json", examples =
                    @ExampleObject(value = """
                            {"success":false,"code":"DEVICE-001","message":"해당 기기를 찾을 수 없습니다.","data":null,"errors":null}
                            """)))
    })
    void heartbeat(
            @CurrentUser CustomUserPrincipal principal,
            @Parameter(description = "기기 ID") @PathVariable Integer deviceId
    );
}
