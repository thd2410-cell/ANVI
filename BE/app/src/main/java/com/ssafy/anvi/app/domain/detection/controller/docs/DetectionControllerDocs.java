package com.ssafy.anvi.app.domain.detection.controller.docs;

import com.ssafy.anvi.app.domain.detection.dto.DetectionRequestDto;
import com.ssafy.anvi.app.domain.detection.dto.DetectionResponseDto;
import com.ssafy.anvi.app.global.security.jwt.CurrentUser;
import com.ssafy.anvi.app.global.security.jwt.CustomUserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "Detection", description = "감지 로그 API")
@SecurityRequirement(name = "bearerAuth")
public interface DetectionControllerDocs {

    @Operation(
            summary = "감지 로그 전송",
            description = """
                    온디바이스 AI(YOLO + VLM)가 부정행위를 감지했을 때 메타데이터와 이미지를 함께 전송합니다.
                    multipart/form-data 형식으로 전송하며, 이미지(image)는 선택 항목입니다.
                    이미지 업로드 실패 시에도 감지 로그는 정상 저장되며 imageS3Key는 null로 반환됩니다.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "감지 로그 저장 성공"),
            @ApiResponse(responseCode = "400", description = "입력값 오류",
                    content = @Content(mediaType = "application/json", examples = {
                            @ExampleObject(name = "COMMON-002 detectionType 오류", value = """
                                    {"success":false,"code":"COMMON-002","message":"detectionType은 SUSPICIOUS 또는 CHEATING이어야 합니다.","data":null,"errors":null}
                                    """),
                            @ExampleObject(name = "COMMON-002 필수 필드 누락", value = """
                                    {"success":false,"code":"COMMON-002","message":"rawInference: must not be null","data":null,"errors":null}
                                    """)
                    })),
            @ApiResponse(responseCode = "403", description = "JWT examineeId와 body examineeId 불일치 (AUTH-002)",
                    content = @Content(mediaType = "application/json", examples =
                    @ExampleObject(value = """
                            {"success":false,"code":"AUTH-002","message":"접근 권한이 없습니다.","data":null,"errors":null}
                            """))),
            @ApiResponse(responseCode = "404", description = "응시자 없음 (EXAMINEE-001)",
                    content = @Content(mediaType = "application/json", examples =
                    @ExampleObject(value = """
                            {"success":false,"code":"EXAMINEE-001","message":"PIN 코드가 올바르지 않습니다.","data":null,"errors":null}
                            """)))
    })
    DetectionResponseDto.Save save(
            @CurrentUser CustomUserPrincipal principal,
            @RequestPart("data") @Valid DetectionRequestDto.Save request,
            @RequestPart(value = "image", required = false) MultipartFile image
    );
}
