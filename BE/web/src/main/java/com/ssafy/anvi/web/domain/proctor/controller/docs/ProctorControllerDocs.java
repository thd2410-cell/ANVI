package com.ssafy.anvi.web.domain.proctor.controller.docs;

import com.ssafy.anvi.web.domain.proctor.dto.ProctorRequestDto;
import com.ssafy.anvi.web.domain.proctor.dto.ProctorResponseDto;
import com.ssafy.anvi.web.global.security.principal.CustomUserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;

@Tag(name = "감독관 프로필 API", description = "로그인한 감독관의 프로필 조회/수정/비밀번호 변경 API")
public interface ProctorControllerDocs {

    /**
     * 인증된 모든 엔드포인트가 공통으로 던질 수 있는 401 사유. 가독성을 위해 한 곳에 정리.
     */
    String AUTH_401_DESC =
            "AUTH-001: 인증 필요 / AUTH-004: 토큰 만료 / AUTH-010: 토큰 무효화 / AUTH-011: 유효하지 않은 토큰 / AUTH-012: 토큰 타입 불일치";

    @Operation(summary = "내 정보 조회", description = "현재 로그인한 감독관의 프로필을 조회합니다.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC),
            @ApiResponse(responseCode = "404", description = "PROCTOR-001: 해당 감독관을 찾을 수 없습니다.")
    })
    ProctorResponseDto.Profile getMe(@Parameter(hidden = true) CustomUserPrincipal principal);

    @Operation(summary = "내 정보 수정", description = "현재 로그인한 감독관의 이름/전화번호/소속 기관을 수정합니다.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "400", description = "COMMON-002: 입력값이 올바르지 않습니다."),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC),
            @ApiResponse(responseCode = "404", description = "PROCTOR-001: 해당 감독관을 찾을 수 없습니다.")
    })
    ProctorResponseDto.Updated updateMe(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            ProctorRequestDto.Update request);

    @Operation(
            summary = "비밀번호 변경",
            description = "현재 비밀번호 검증 후 새 비밀번호로 변경합니다. 성공 시 기존 모든 세션이 폐기됩니다."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "400", description = "PROCTOR-003: 현재 비밀번호가 일치하지 않습니다."),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC),
            @ApiResponse(responseCode = "404", description = "PROCTOR-001: 해당 감독관을 찾을 수 없습니다.")
    })
    ProctorResponseDto.Message changePassword(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            ProctorRequestDto.ChangePassword request,
            @Parameter(hidden = true) HttpServletResponse response);

    @Operation(
            summary = "회원 탈퇴 코드 발송",
            description = "현재 로그인한 감독관의 등록 이메일로 6자리 인증 코드를 발송합니다."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC),
            @ApiResponse(responseCode = "404", description = "PROCTOR-001: 해당 감독관을 찾을 수 없습니다."),
            @ApiResponse(responseCode = "429", description = "AUTH-006: 인증 코드 재발송은 잠시 후 가능합니다."),
            @ApiResponse(responseCode = "500", description = "AUTH-009: 이메일 전송에 실패했습니다.")
    })
    ProctorResponseDto.Message sendWithdrawalCode(@Parameter(hidden = true) CustomUserPrincipal principal);

    @Operation(
            summary = "회원 탈퇴",
            description = "현재 비밀번호와 이메일 인증 코드를 검증한 뒤 계정을 탈퇴 처리(soft delete)하고 모든 세션을 폐기합니다."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "400", description = "PROCTOR-003: 현재 비밀번호가 일치하지 않습니다. / AUTH-007: 인증 코드가 올바르지 않거나 만료되었습니다."),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC),
            @ApiResponse(responseCode = "404", description = "PROCTOR-001: 해당 감독관을 찾을 수 없습니다.")
    })
    ProctorResponseDto.Message withdraw(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            ProctorRequestDto.Withdraw request,
            @Parameter(hidden = true) HttpServletResponse response);
}
