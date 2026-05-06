package com.ssafy.anvi.web.domain.exam.controller.docs;

import com.ssafy.anvi.web.domain.exam.dto.ExamRequestDto;
import com.ssafy.anvi.web.domain.exam.dto.ExamResponseDto;
import com.ssafy.anvi.web.global.security.principal.CustomUserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "시험 관리 API", description = "감독관의 시험 생성/조회/수정/삭제/상태 전이 API")
public interface ExamControllerDocs {

    /**
     * 인증된 모든 엔드포인트가 공통으로 던질 수 있는 401 사유.
     */
    String AUTH_401_DESC =
            "AUTH-001: 인증 필요 / AUTH-004: 토큰 만료 / AUTH-010: 토큰 무효화 / AUTH-011: 유효하지 않은 토큰 / AUTH-012: 토큰 타입 불일치";

    @Operation(
            summary = "시험 생성",
            description = "새로운 시험을 생성합니다. UUID 기반 access URL이 자동 발급되고, 초기 상태(EXM_SCH) 이력이 생성됩니다."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "400", description = "COMMON-002: 입력값이 올바르지 않습니다. / EXAM-003: 시험 시작/종료 시각이 올바르지 않습니다."),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC),
            @ApiResponse(responseCode = "404", description = "PROCTOR-001: 해당 감독관을 찾을 수 없습니다.")
    })
    ExamResponseDto.Created create(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            @Valid ExamRequestDto.Create request);

    @Operation(
            summary = "시험 달력 조회",
            description = """
                    선택한 년-월에 시험이 잡힌 날짜와 그 날짜의 대표 상태를 반환합니다.
                    한 날짜에 여러 시험이 있으면 우선순위(IN_PROGRESS > SCHEDULED > COMPLETED > CANCELLED)로 단일 상태 1개만 노출합니다.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "400", description = "COMMON-002 / EXAM-007: yearMonth 형식이 올바르지 않습니다."),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC)
    })
    ExamResponseDto.Calendar calendar(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            @Pattern(regexp = "^\\d{4}-(0[1-9]|1[0-2])$",
                    message = "yearMonth 형식은 YYYY-MM 입니다.") String yearMonth);

    @Operation(
            summary = "당일 시험 목록 조회",
            description = "선택한 날짜에 시작이 잡힌 시험을 offset paging 으로 반환합니다. 정렬은 scheduledStart ASC 고정."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "400", description = "COMMON-002: 입력값이 올바르지 않습니다."),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC)
    })
    ExamResponseDto.ExamList byDate(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            LocalDate date,
            @Min(value = 0, message = "page는 0 이상이어야 합니다.") int page,
            @Min(value = 1, message = "size는 1 이상이어야 합니다.")
            @Max(value = 50, message = "size는 50 이하여야 합니다.") int size);

    @Operation(
            summary = "시험 목록 조회 (무한 스크롤)",
            description = """
                    감독관 본인의 시험을 cursor 기반으로 반환합니다.
                    - status 미지정 / 종료(COMPLETED, CANCELLED) → scheduledStart DESC
                    - 예정(SCHEDULED, IN_PROGRESS) → scheduledStart ASC
                    응답의 nextCursor 를 그대로 다음 호출의 cursor 로 전달하세요.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "400", description = "COMMON-002 / EXAM-004: 유효하지 않은 상태 코드 / EXAM-008: cursor 값이 유효하지 않습니다."),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC)
    })
    ExamResponseDto.ExamCursorList list(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            @Parameter(description = "필터링할 상태 (다중 가능). 예: ?status=SCHEDULED&status=IN_PROGRESS",
                    array = @ArraySchema(schema = @Schema(type = "string",
                            allowableValues = {"SCHEDULED", "IN_PROGRESS", "COMPLETED", "CANCELLED"})))
            List<String> status,
            @Parameter(description = "이전 응답의 nextCursor 값. 첫 페이지는 비워서 호출하세요. "
                    + "(서버 발급 예시: MTcxNDU2OTYwMDAwMDo3)") String cursor,
            @Min(value = 1, message = "limit은 1 이상이어야 합니다.")
            @Max(value = 50, message = "limit은 50 이하여야 합니다.") int limit);

    @Operation(summary = "시험 상세 조회", description = "특정 시험의 상세 정보와 현재 상태를 조회합니다.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC),
            @ApiResponse(responseCode = "404", description = "EXAM-001: 해당 시험을 찾을 수 없습니다.")
    })
    ExamResponseDto.Detail detail(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            Integer examId);

    @Operation(
            summary = "시험 수정",
            description = "SCHEDULED 상태의 시험만 수정할 수 있습니다. null 이 아닌 필드만 반영됩니다."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "400", description = "COMMON-002 / EXAM-003 / EXAM-006: 예정(SCHEDULED) 상태의 시험만 수정할 수 있습니다."),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC),
            @ApiResponse(responseCode = "404", description = "EXAM-001")
    })
    ExamResponseDto.Updated update(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            Integer examId,
            @Valid ExamRequestDto.Update request);

    @Operation(
            summary = "시험 삭제",
            description = "SCHEDULED 상태의 시험만 삭제할 수 있습니다."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "400", description = "EXAM-006: 예정(SCHEDULED) 상태의 시험만 삭제할 수 있습니다."),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC),
            @ApiResponse(responseCode = "404", description = "EXAM-001")
    })
    ExamResponseDto.Message delete(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            Integer examId);

    @Operation(
            summary = "시험 상태 변경",
            description = """
                    허용 전이 규칙:
                    - SCHEDULED → IN_PROGRESS / CANCELLED
                    - IN_PROGRESS → COMPLETED
                    - COMPLETED / CANCELLED : 종단 상태
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "400", description = "COMMON-002 / EXAM-004: 유효하지 않은 상태 코드 / EXAM-005: 허용되지 않은 상태 전이"),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC),
            @ApiResponse(responseCode = "404", description = "EXAM-001")
    })
    ExamResponseDto.StatusChanged changeStatus(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            Integer examId,
            @Valid ExamRequestDto.ChangeStatus request);

    @Operation(summary = "시험 상태 이력 조회", description = "특정 시험의 모든 상태 전이 이력을 최신순으로 반환합니다.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC),
            @ApiResponse(responseCode = "404", description = "EXAM-001")
    })
    ExamResponseDto.StatusHistory statusHistory(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            Integer examId);

    @Operation(
            summary = "시험 종합 대시보드",
            description = """
                    진행 중인 시험 관리 페이지 상단의 종합 대시보드 — 응시자 상태별 카운트
                    (전체/등록/접속/완료/결시/연결끊김) + 감지 로그 통계 (CHEATING/SUSPICIOUS, verdict별) 를 한 번에 반환합니다.
                    disconnected는 device 도메인의 DEV_DIS 응시자 수 (시험에 속한 응시자 각자의 latest device의 latest 상태가 DEV_DIS 인 수).
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC),
            @ApiResponse(responseCode = "404", description = "EXAM-001")
    })
    ExamResponseDto.Dashboard dashboard(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            Integer examId);
}
