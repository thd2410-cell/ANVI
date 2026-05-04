package com.ssafy.anvi.app.domain.device.controller.docs;

import com.ssafy.anvi.app.domain.device.dto.DeviceRequestDto;
import com.ssafy.anvi.app.domain.device.dto.DeviceResponseDto;
import com.ssafy.anvi.app.domain.device.dto.PrecheckRequestDto;
import com.ssafy.anvi.app.domain.device.dto.PrecheckResponseDto;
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
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;

@Tag(name = "Device", description = "기기 관리 API")
@SecurityRequirement(name = "bearerAuth")
public interface DeviceControllerDocs {

    @Operation(summary = "기기 등록", description = "PIN 로그인 직후 기기 정보를 등록합니다. 재접속 시 기존 기기를 재사용하고 사전 점검을 초기화합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "기기 등록 성공"),
            @ApiResponse(responseCode = "401", description = "토큰 없음 또는 만료",
                    content = @Content(mediaType = "application/json", examples = {
                            @ExampleObject(name = "AUTH-001 토큰 없음", value = """
                                    {"success":false,"code":"AUTH-001","message":"인증이 필요합니다.","data":null,"errors":null}
                                    """),
                            @ExampleObject(name = "EXAMINEE-002 토큰 만료", value = """
                                    {"success":false,"code":"EXAMINEE-002","message":"토큰이 만료되었거나 유효하지 않습니다.","data":null,"errors":null}
                                    """)
                    })),
            @ApiResponse(responseCode = "404", description = "응시자 없음 (EXAMINEE-001)",
                    content = @Content(mediaType = "application/json", examples =
                    @ExampleObject(value = """
                            {"success":false,"code":"EXAMINEE-001","message":"PIN이 올바르지 않습니다.","data":null,"errors":null}
                            """)))
    })
    DeviceResponseDto.Register register(@CurrentUser CustomUserPrincipal principal, @Valid @RequestBody DeviceRequestDto.Register request);


    @Operation(summary = "사전 점검 - 기기 상태 정보 체크 단계", description = "배터리 용량 체크와 기기 상태 정보를 저장합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "저장 성공"),
            @ApiResponse(responseCode = "400", description = "필수 필드 누락",
                    content = @Content(mediaType = "application/json", examples =
                    @ExampleObject(value = """
                        {"success":false,"code":"COMMON-001","message":"batteryOptimizationOff: must not be null","data":null,"errors":null}
                        """))),
            @ApiResponse(responseCode = "403", description = "본인 기기가 아님 (AUTH-002)",
                    content = @Content(mediaType = "application/json", examples =
                    @ExampleObject(value = """
                        {"success":false,"code":"AUTH-002","message":"접근 권한이 없습니다.","data":null,"errors":null}
                        """))),
            @ApiResponse(responseCode = "404", description = "기기 없음 또는 사전 점검 레코드 없음",
                    content = @Content(mediaType = "application/json", examples = {
                            @ExampleObject(name = "DEVICE-001", value = """
                                {"success":false,"code":"DEVICE-001","message":"해당 기기를 찾을 수 없습니다.","data":null,"errors":null}
                                """),
                            @ExampleObject(name = "PRECHECK-001", value = """
                                {"success":false,"code":"PRECHECK-001","message":"사전 점검 결과가 존재하지 않습니다.","data":null,"errors":null}
                                """)
                    }))
    })
    PrecheckResponseDto.StepResult saveBatteryPrecheck(
            @CurrentUser CustomUserPrincipal principal,
            @Parameter(description = "기기 ID") @PathVariable Integer deviceId,
            @Valid @RequestBody PrecheckRequestDto.Battery request
    );


    @Operation(summary = "사전 점검 - 본인 확인 단계", description = "OCR로 추출한 응시자 이름을 전송하면 서버가 DB의 이름과 비교해 본인 확인 결과를 반환합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "저장 성공 (identityVerified: true/false 로 결과 반환)"),
            @ApiResponse(responseCode = "400", description = "이름 누락 또는 빈 문자열",
                    content = @Content(mediaType = "application/json", examples =
                    @ExampleObject(value = """
                        {"success":false,"code":"COMMON-001","message":"extractedName: must not be blank","data":null,"errors":null}
                        """))),
            @ApiResponse(responseCode = "403", description = "본인 기기가 아님 (AUTH-002)",
                    content = @Content(mediaType = "application/json", examples =
                    @ExampleObject(value = """
                        {"success":false,"code":"AUTH-002","message":"접근 권한이 없습니다.","data":null,"errors":null}
                        """))),
            @ApiResponse(responseCode = "404", description = "기기 없음 또는 사전 점검 레코드 없음",
                    content = @Content(mediaType = "application/json", examples = {
                            @ExampleObject(name = "DEVICE-001", value = """
                                {"success":false,"code":"DEVICE-001","message":"해당 기기를 찾을 수 없습니다.","data":null,"errors":null}
                                """),
                            @ExampleObject(name = "PRECHECK-001", value = """
                                {"success":false,"code":"PRECHECK-001","message":"사전 점검 결과가 존재하지 않습니다.","data":null,"errors":null}
                                """)
                    }))
    })
    PrecheckResponseDto.StepResult saveIdentityPrecheck(
            @CurrentUser CustomUserPrincipal principal,
            @Parameter(description = "기기 ID") @PathVariable Integer deviceId,
            @Valid @RequestBody PrecheckRequestDto.Identity request
    );


    @Operation(summary = "사전 점검 - 환경 촬영 단계", description = "온디바이스 금지 물품 탐지 결과를 저장합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "저장 성공"),
            @ApiResponse(responseCode = "400", description = "필수 필드 누락",
                    content = @Content(mediaType = "application/json", examples =
                    @ExampleObject(value = """
                        {"success":false,"code":"COMMON-001","message":"environmentVerified: must not be null","data":null,"errors":null}
                        """))),
            @ApiResponse(responseCode = "403", description = "본인 기기가 아님 (AUTH-002)",
                    content = @Content(mediaType = "application/json", examples =
                    @ExampleObject(value = """
                        {"success":false,"code":"AUTH-002","message":"접근 권한이 없습니다.","data":null,"errors":null}
                        """))),
            @ApiResponse(responseCode = "404", description = "기기 없음 또는 사전 점검 레코드 없음",
                    content = @Content(mediaType = "application/json", examples = {
                            @ExampleObject(name = "DEVICE-001", value = """
                                {"success":false,"code":"DEVICE-001","message":"해당 기기를 찾을 수 없습니다.","data":null,"errors":null}
                                """),
                            @ExampleObject(name = "PRECHECK-001", value = """
                                {"success":false,"code":"PRECHECK-001","message":"사전 점검 결과가 존재하지 않습니다.","data":null,"errors":null}
                                """)
                    }))
    })
    PrecheckResponseDto.StepResult saveEnvironmentPrecheck(
            @CurrentUser CustomUserPrincipal principal,
            @Parameter(description = "기기 ID") @PathVariable Integer deviceId,
            @Valid @RequestBody PrecheckRequestDto.Environment request
    );


    @Operation(summary = "사전 점검 - 카메라 위치 단계", description = "카메라 위치 확인 완료 여부를 저장합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "저장 성공"),
            @ApiResponse(responseCode = "400", description = "필수 필드 누락",
                    content = @Content(mediaType = "application/json", examples =
                    @ExampleObject(value = """
                        {"success":false,"code":"COMMON-001","message":"cameraPositionVerified: must not be null","data":null,"errors":null}
                        """))),
            @ApiResponse(responseCode = "403", description = "본인 기기가 아님 (AUTH-002)",
                    content = @Content(mediaType = "application/json", examples =
                    @ExampleObject(value = """
                        {"success":false,"code":"AUTH-002","message":"접근 권한이 없습니다.","data":null,"errors":null}
                        """))),
            @ApiResponse(responseCode = "404", description = "기기 없음 또는 사전 점검 레코드 없음",
                    content = @Content(mediaType = "application/json", examples = {
                            @ExampleObject(name = "DEVICE-001", value = """
                                {"success":false,"code":"DEVICE-001","message":"해당 기기를 찾을 수 없습니다.","data":null,"errors":null}
                                """),
                            @ExampleObject(name = "PRECHECK-001", value = """
                                {"success":false,"code":"PRECHECK-001","message":"사전 점검 결과가 존재하지 않습니다.","data":null,"errors":null}
                                """)
                    }))
    })
    PrecheckResponseDto.StepResult saveCameraPrecheck(
            @CurrentUser CustomUserPrincipal principal,
            @Parameter(description = "기기 ID") @PathVariable Integer deviceId,
            @Valid @RequestBody PrecheckRequestDto.Camera request
    );


    @Operation(summary = "사전 점검 결과 조회", description = "현재 세션의 사전 점검 완료 상태를 조회합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "조회 성공"),
            @ApiResponse(responseCode = "403", description = "본인 기기가 아님 (AUTH-002)",
                    content = @Content(mediaType = "application/json", examples =
                    @ExampleObject(value = """
                        {"success":false,"code":"AUTH-002","message":"접근 권한이 없습니다.","data":null,"errors":null}
                        """))),
            @ApiResponse(responseCode = "404", description = "기기 없음 또는 사전 점검 레코드 없음",
                    content = @Content(mediaType = "application/json", examples = {
                            @ExampleObject(name = "DEVICE-001", value = """
                                {"success":false,"code":"DEVICE-001","message":"해당 기기를 찾을 수 없습니다.","data":null,"errors":null}
                                """),
                            @ExampleObject(name = "PRECHECK-001", value = """
                                {"success":false,"code":"PRECHECK-001","message":"사전 점검 결과가 존재하지 않습니다.","data":null,"errors":null}
                                """)
                    }))
    })
    PrecheckResponseDto.Detail getPrecheck(
            @CurrentUser CustomUserPrincipal principal,
            @Parameter(description = "기기 ID") @PathVariable Integer deviceId
    );

    @Operation(summary = "AI 추론 자원 업데이트", description = "TFLite 초기화 완료 후 NPU/GPU/CPU 중 사용 가능한 추론 자원을 서버에 전송합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "업데이트 성공"),
            @ApiResponse(responseCode = "400", description = "허용값 위반 (NPU/GPU/CPU 외) 또는 필드 누락",
                    content = @Content(mediaType = "application/json", examples = {
                            @ExampleObject(name = "COMMON-001 필드 누락", value = """
                            {"success":false,"code":"COMMON-001","message":"aiDelegate: must not be null","data":null,"errors":null}
                            """),
                            @ExampleObject(name = "COMMON-002 패턴 위반", value = """
                            {"success":false,"code":"COMMON-002","message":"aiDelegate는 NPU, GPU, CPU 중 하나여야 합니다.","data":null,"errors":null}
                            """)
                    })),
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
    DeviceResponseDto.AiDelegate updateAiDelegate(
            @CurrentUser CustomUserPrincipal principal,
            @Parameter(description = "기기 ID") @PathVariable Integer deviceId,
            @Valid @RequestBody DeviceRequestDto.UpdateAiDelegate request
    );

    @Operation(summary = "기기 상태 변경", description = "기기 상태를 변경하고 이력을 기록합니다. DEV_PAU는 백그라운드 전환, DEV_DIS는 연결 끊김, DEV_CMP는 시험 완료입니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "상태 변경 성공"),
            @ApiResponse(responseCode = "400", description = "허용되지 않는 상태 코드 (DEVICE-003)",
                    content = @Content(mediaType = "application/json", examples =
                    @ExampleObject(value = """
                    {"success":false,"code":"DEVICE-003","message":"유효하지 않은 기기 상태 코드입니다.","data":null,"errors":null}
                    """))),
            @ApiResponse(responseCode = "403", description = "본인 기기가 아님 (AUTH-002)",
                    content = @Content(mediaType = "application/json", examples =
                    @ExampleObject(value = """
                    {"success":false,"code":"AUTH-002","message":"접근 권한이 없습니다.","data":null,"errors":null}
                    """))),
            @ApiResponse(responseCode = "404", description = "기기 없음 (DEVICE-001)",
                    content = @Content(mediaType = "application/json", examples =
                    @ExampleObject(value = """
                    {"success":false,"code":"DEVICE-001","message":"해당 기기를 찾을 수 없습니다.","data":null,"errors":null}
                    """))),
            @ApiResponse(responseCode = "409", description = "허용되지 않는 상태 전이 (DEVICE-004)",
                    content = @Content(mediaType = "application/json", examples =
                    @ExampleObject(value = """
                    {"success":false,"code":"DEVICE-004","message":"허용되지 않는 기기 상태 전이입니다.","data":null,"errors":null}
                    """)))
    })
    DeviceResponseDto.StatusChanged updateStatus(
            @CurrentUser CustomUserPrincipal principal,
            @Parameter(description = "기기 ID") @PathVariable Integer deviceId,
            @Valid @RequestBody DeviceRequestDto.UpdateStatus request
    );
}
