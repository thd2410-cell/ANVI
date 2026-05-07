package com.ssafy.anvi.web.domain.examinee.controller.docs;

import com.ssafy.anvi.web.domain.examinee.dto.ExamineeRequestDto;
import com.ssafy.anvi.web.domain.examinee.dto.ExamineeResponseDto;
import com.ssafy.anvi.web.global.security.principal.CustomUserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@Tag(name = "응시자 관리 API", description = "감독관의 응시자 등록/수정/조회/삭제/PIN 재발급 API")
public interface ExamineeControllerDocs {

    String AUTH_401_DESC =
            "AUTH-001: 인증 필요 / AUTH-004: 토큰 만료 / AUTH-010: 토큰 무효화 / AUTH-011: 유효하지 않은 토큰 / AUTH-012: 토큰 타입 불일치";

    @Operation(
            summary = "응시자 등록",
            description = """
                    시험에 응시자를 등록하고 6자리 PIN 을 자동 생성합니다.
                    PIN 은 트랜잭션 커밋 후 응시자 이메일로 발송됩니다 (메일 발송 실패는 API 응답에 영향 없음, 감독관이 PIN 재발급으로 복구 가능).
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "400", description = "COMMON-002 / EXAMINEE-003: 정원 초과 / EXAMINEE-004: 종료/취소된 시험"),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC),
            @ApiResponse(responseCode = "404", description = "EXAM-001: 해당 시험을 찾을 수 없습니다."),
            @ApiResponse(responseCode = "409", description = "EXAMINEE-006: 해당 시험에 이미 등록된 이메일입니다."),
            @ApiResponse(responseCode = "500", description = "EXAMINEE-005: PIN 생성 실패")
    })
    ExamineeResponseDto.Created register(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            Integer examId,
            @Valid ExamineeRequestDto.Register request);

    @Operation(
            summary = "응시자 목록 조회",
            description = """
                    특정 시험에 등록된 응시자 목록을 페이지 단위로 반환합니다. 정렬은 createdAt ASC 고정.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "400", description = "COMMON-002: 입력값이 올바르지 않습니다."),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC),
            @ApiResponse(responseCode = "404", description = "EXAM-001")
    })
    ExamineeResponseDto.ExamineeList list(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            Integer examId,
            @Min(value = 0, message = "page는 0 이상이어야 합니다.") int page,
            @Min(value = 1, message = "size는 1 이상이어야 합니다.")
            @Max(value = 100, message = "size는 100 이하여야 합니다.") int size);

    @Operation(
            summary = "응시자 상세 대시보드",
            description = """
                    응시자 상세 페이지(실시간 시험 리포트) 의 헤더/통계/시나리오 분포 영역에 필요한 데이터를
                    한 번에 반환합니다. 감지 타임라인 본체는 별도 GET /detection-log?examineeId=... 호출 유지.
                    deviceConnectionStatus는 device의 latest 상태 (CONNECTED/DISCONNECTED/COMPLETED).
                    응시자에게 device가 없거나 status 이력이 0건이면 null.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC),
            @ApiResponse(responseCode = "404", description = "EXAMINEE-001")
    })
    ExamineeResponseDto.Dashboard dashboard(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            Integer examineeId);

    @Operation(summary = "응시자 상세 조회",
            description = "응시자 기본 정보 + 현재 상태 + device + precheck 결과를 반환합니다. " +
                    "응시자에게 device가 없으면 device와 precheck 모두 null, device는 있는데 precheck가 없으면 precheck만 null.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC),
            @ApiResponse(responseCode = "404", description = "EXAMINEE-001: 해당 응시자를 찾을 수 없습니다.")
    })
    ExamineeResponseDto.Detail detail(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            Integer examineeId);

    @Operation(summary = "응시자 수정",
            description = """
                    이름 또는 이메일을 수정합니다. null 이 아닌 필드만 반영됩니다.
                    이메일이 실제로 변경되는 경우 같은 시험 내 중복 검사를 수행하고,
                    트랜잭션 커밋 후 기존 PIN 을 새 이메일로 재발송합니다. (PIN 재생성이 필요하면 PIN 재발급을 호출)
                    """)
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "400", description = "COMMON-002"),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC),
            @ApiResponse(responseCode = "404", description = "EXAMINEE-001"),
            @ApiResponse(responseCode = "409", description = "EXAMINEE-006: 해당 시험에 이미 등록된 이메일입니다.")
    })
    ExamineeResponseDto.Updated update(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            Integer examineeId,
            @Valid ExamineeRequestDto.Update request);

    @Operation(
            summary = "PIN 코드 재발급",
            description = "응시자의 PIN 코드를 새로 생성하고 이메일로 재발송합니다."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC),
            @ApiResponse(responseCode = "404", description = "EXAMINEE-001"),
            @ApiResponse(responseCode = "500", description = "EXAMINEE-005: PIN 생성 실패")
    })
    ExamineeResponseDto.PinReissued reissuePin(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            Integer examineeId);

    @Operation(summary = "응시자 삭제", description = "응시자를 논리 삭제합니다.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC),
            @ApiResponse(responseCode = "404", description = "EXAMINEE-001")
    })
    ExamineeResponseDto.Message delete(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            Integer examineeId);

    @Operation(summary = "응시자 상태 이력 조회", description = "응시자의 모든 상태 전이 이력을 최신순으로 반환합니다.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC),
            @ApiResponse(responseCode = "404", description = "EXAMINEE-001")
    })
    ExamineeResponseDto.StatusHistory statusHistory(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            Integer examineeId);
}
