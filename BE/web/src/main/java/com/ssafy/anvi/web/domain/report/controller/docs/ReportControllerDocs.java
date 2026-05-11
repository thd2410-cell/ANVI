package com.ssafy.anvi.web.domain.report.controller.docs;

import com.ssafy.anvi.web.domain.report.dto.ReportResponseDto;
import com.ssafy.anvi.web.global.security.principal.CustomUserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "리포트 발송 API", description = "감독관의 시험 리포트 일괄 발송 API")
public interface ReportControllerDocs {

    String AUTH_401_DESC =
            "AUTH-001: 인증 필요 / AUTH-004: 토큰 만료 / AUTH-010: 토큰 무효화 / AUTH-011: 유효하지 않은 토큰 / AUTH-012: 토큰 타입 불일치";

    @Operation(
            summary = "시험 리포트 일괄 발송",
            description = """
                    시험에 등록된 응시자 각각의 PDF 리포트를 생성하고 이메일로 일괄 발송합니다.
                    비동기 작업 — 즉시 응답하고 백그라운드에서 처리합니다.

                    호출 가능 조건
                    - 시험이 COMPLETED 상태일 때만 가능. EXM_CMP가 아닌 경우 409 REPORT-001
                    - 응시자 0명이면 400 REPORT-002

                    자동/수동 발송
                    - EXM_CMP 전이 시 시스템이 자동으로 1회 호출함
                    - 이 endpoint를 감독관이 직접 호출하면 동일 응시자에게 다시 발송됨
                    - 자동 1회 + 수동 N회 모두 정상 동작 — 중복 발송 책임은 호출자 (멱등성 책임은 호출자)

                    응답
                    - dispatchedCount는 큐잉(디스패치 시도) 성공한 응시자 수. 실제 SMTP 발송 성공 여부와 무관.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "400", description = "REPORT-002: 발송 대상 응시자가 없습니다."),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC),
            @ApiResponse(responseCode = "404", description = "EXAM-001: 해당 시험을 찾을 수 없습니다."),
            @ApiResponse(responseCode = "409", description = "REPORT-001: 시험이 COMPLETED 상태가 아닙니다.")
    })
    ReportResponseDto.Dispatched dispatch(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            Integer examId);
}
