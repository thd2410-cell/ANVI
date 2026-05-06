package com.ssafy.anvi.web.domain.device.controller.docs;

import com.ssafy.anvi.web.domain.device.dto.DeviceResponseDto;
import com.ssafy.anvi.web.global.security.principal.CustomUserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "기기 정보 API", description = "감독관의 응시자 기기 정보/상태 이력 조회 API")
public interface DeviceControllerDocs {

    String AUTH_401_DESC =
            "AUTH-001: 인증 필요 / AUTH-004: 토큰 만료 / AUTH-010: 토큰 무효화 / AUTH-011: 유효하지 않은 토큰 / AUTH-012: 토큰 타입 불일치";

    @Operation(
            summary = "응시자 현재 기기 정보 조회",
            description = "응시자의 가장 최근 device 1건과 현재 연결 상태를 반환합니다."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC),
            @ApiResponse(responseCode = "404",
                    description = "EXAMINEE-001: 응시자 미존재 또는 타 감독관 소유 / DEVICE-002: 응시자에게 등록된 기기가 없습니다.")
    })
    DeviceResponseDto.Info getByExaminee(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            Integer examineeId);

    @Operation(
            summary = "기기 상태 이력 조회",
            description = "특정 기기의 연결 상태 변경 이력(DEV_CON / DEV_DIS / DEV_CMP)을 최신순으로 반환합니다. " +
                    "code는 DB raw 값(trim 처리) 그대로 노출."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC),
            @ApiResponse(responseCode = "404",
                    description = "DEVICE-001: 기기 미존재 또는 타 감독관 소유")
    })
    DeviceResponseDto.StatusHistory statusHistory(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            Integer deviceId);
}
