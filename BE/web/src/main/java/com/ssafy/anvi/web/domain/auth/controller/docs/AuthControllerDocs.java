package com.ssafy.anvi.web.domain.auth.controller.docs;

import com.ssafy.anvi.web.domain.auth.dto.AuthRequestDto;
import com.ssafy.anvi.web.domain.auth.dto.AuthResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Tag(name = "감독관 인증 API", description = "감독관 회원가입/로그인/로그아웃/토큰 재발급 API")
public interface AuthControllerDocs {

    String REFRESH_COOKIE_NAME = "ANVI_REFRESH";

    @Operation(summary = "회원가입", description = "감독관 계정을 생성합니다.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "400", description = "COMMON-002: 입력값이 올바르지 않습니다."),
            @ApiResponse(responseCode = "409", description = "PROCTOR-002: 이미 사용 중인 이메일입니다.")
    })
    AuthResponseDto.SignUp signUp(AuthRequestDto.SignUp request);

    @Operation(
            summary = "로그인",
            description = "이메일/비밀번호로 로그인합니다."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공 (Set-Cookie: " + REFRESH_COOKIE_NAME + " 헤더 포함)"),
            @ApiResponse(responseCode = "400", description = "COMMON-002: 입력값이 올바르지 않습니다."),
            @ApiResponse(responseCode = "401", description = "AUTH-003: 이메일 또는 비밀번호가 올바르지 않습니다."),
            @ApiResponse(responseCode = "429", description = "AUTH-014: 요청이 너무 많습니다. 잠시 후 다시 시도해 주세요.")
    })
    AuthResponseDto.Login login(AuthRequestDto.Login request, @Parameter(hidden = true) HttpServletResponse response);

    @Operation(
            summary = "로그아웃",
            description = "Refresh Token을 검증·폐기합니다."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공 (Set-Cookie: " + REFRESH_COOKIE_NAME + "=; Max-Age=0)"),
            @ApiResponse(responseCode = "401", description =
                    "AUTH-004: 토큰 만료 / AUTH-005: 유효하지 않은 Refresh Token / AUTH-012: 토큰 타입 불일치")
    })
    AuthResponseDto.Message logout(
            @Parameter(hidden = true) HttpServletRequest request,
            @Parameter(hidden = true) HttpServletResponse response);

    @Operation(
            summary = "토큰 재발급",
            description = "새 Access Token을 body로 반환하고, 새 Refresh Token을 HttpOnly 쿠키로 재발급합니다. " +
                    "회전 후 폐기된 구 토큰 재사용 시 모든 세션이 강제 종료됩니다."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공 (Set-Cookie: " + REFRESH_COOKIE_NAME + " 재발급)"),
            @ApiResponse(responseCode = "401", description =
                    "AUTH-004: 토큰 만료 / AUTH-005: 유효하지 않은 Refresh Token / AUTH-012: 토큰 타입 불일치 / AUTH-013: 재사용된 Refresh Token 감지")
    })
    AuthResponseDto.Token refresh(
            @Parameter(hidden = true) HttpServletRequest request,
            @Parameter(hidden = true) HttpServletResponse response);

    @Operation(
            summary = "비밀번호 재설정 코드 발송",
            description = "입력한 이메일로 6자리 인증 코드를 발송합니다. " +
                    "보안상 등록 여부와 무관하게 200을 반환하며, 미등록 이메일에는 실제 발송이 일어나지 않습니다."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "400", description = "COMMON-002: 입력값이 올바르지 않습니다."),
            @ApiResponse(responseCode = "429", description =
                    "AUTH-006: 인증 코드 재발송 쿨다운 / AUTH-014: rate limit 초과"),
            @ApiResponse(responseCode = "500", description = "AUTH-009: 이메일 전송에 실패했습니다.")
    })
    AuthResponseDto.Message sendPasswordCode(AuthRequestDto.SendPasswordCode request);

    @Operation(
            summary = "비밀번호 재설정",
            description = "이메일/코드/새 비밀번호로 비밀번호를 변경합니다. 성공 시 기존 모든 세션이 폐기되며 Refresh Token 쿠키도 함께 삭제됩니다."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공 (Set-Cookie: " + REFRESH_COOKIE_NAME + "=; Max-Age=0)"),
            @ApiResponse(responseCode = "400", description =
                    "AUTH-007: 인증 코드가 올바르지 않거나 만료 / AUTH-008: 새 비밀번호 확인 불일치"),
            @ApiResponse(responseCode = "429", description = "AUTH-014: rate limit 초과")
    })
    AuthResponseDto.Message resetPassword(
            AuthRequestDto.ResetPassword request,
            @Parameter(hidden = true) HttpServletResponse response);
}
