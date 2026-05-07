package com.ssafy.anvi.web.domain.precheck.controller.docs;

import com.ssafy.anvi.web.domain.precheck.dto.PrecheckResponseDto;
import com.ssafy.anvi.web.global.security.principal.CustomUserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "사전 점검 API", description = "감독관의 응시자 사전 점검 결과 조회 API")
public interface PrecheckControllerDocs {

    String AUTH_401_DESC =
            "AUTH-001: 인증 필요 / AUTH-004: 토큰 만료 / AUTH-010: 토큰 무효화 / AUTH-011: 유효하지 않은 토큰 / AUTH-012: 토큰 타입 불일치";

    @Operation(
            summary = "응시자 사전 점검 결과 조회",
            description = """
                    응시자의 latest device의 latest precheck 결과 1건을 반환합니다.
                    App Server가 세션마다 신규 precheck row를 INSERT 하므로 가장 최근 row만 노출됩니다.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC),
            @ApiResponse(responseCode = "404",
                    description = "EXAMINEE-001: 응시자 미존재 또는 타 감독관 소유 / " +
                            "DEVICE-002: 응시자에게 등록된 기기가 없습니다 (앱 미접속) / " +
                            "PRECHECK-001: 기기 등록은 있는데 점검 미완료")
    })
    PrecheckResponseDto.Result getByExaminee(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            Integer examineeId);
}
