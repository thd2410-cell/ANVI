package com.ssafy.anvi.web.domain.detection.controller.docs;

import com.ssafy.anvi.web.domain.detection.dto.DetectionLogRequestDto;
import com.ssafy.anvi.web.domain.detection.dto.DetectionLogResponseDto;
import com.ssafy.anvi.web.global.security.principal.CustomUserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@Tag(name = "감지 로그 API", description = "감독관의 AI 감지 로그 조회 + 최종 판정 API")
public interface DetectionLogControllerDocs {

    String AUTH_401_DESC =
            "AUTH-001: 인증 필요 / AUTH-004: 토큰 만료 / AUTH-010: 토큰 무효화 / AUTH-011: 유효하지 않은 토큰 / AUTH-012: 토큰 타입 불일치";

    @Operation(
            summary = "감지 로그 목록 조회",
            description = """
                    특정 응시자 또는 시험의 AI 감지 로그를 페이지 단위로 반환합니다. 정렬은 detectedAt DESC 고정.
                    examineeId / examId 중 최소 하나는 필수 — 둘 다 비어있으면 DETECTION-003 으로 거절합니다.
                    타 감독관 소유 자원에 대한 필터는 EXAM-001 / EXAMINEE-001 (404) 로 응답합니다 (존재 여부 비공개).

                    verdict 파라미터: pending(verdict IS NULL) / confirmed(=TRUE) / falsePositive(=FALSE).
                    미지정 시 필터 없음. 알 수 없는 값은 COMMON-002.
                    "진행 중인 시험 관리" 페이지의 실시간 알림 컴포넌트가 verdict=pending 으로 미처리만 폴링하는 데 사용.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "400",
                    description = "COMMON-002: 입력값이 올바르지 않습니다. / DETECTION-003: examineeId 또는 examId 중 하나는 필수입니다."),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC),
            @ApiResponse(responseCode = "404", description = "EXAM-001 / EXAMINEE-001 (타 감독관 자원 포함)")
    })
    DetectionLogResponseDto.LogList list(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            Integer examineeId,
            Integer examId,
            String detectionType,
            String verdict,
            @Min(value = 0, message = "page는 0 이상이어야 합니다.") int page,
            @Min(value = 1, message = "size는 1 이상이어야 합니다.")
            @Max(value = 100, message = "size는 100 이하여야 합니다.") int size);

    @Operation(
            summary = "감지 로그 상세 조회",
            description = "특정 감지 로그의 상세 정보(원본 추론 JSON 포함)를 반환합니다."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC),
            @ApiResponse(responseCode = "404", description = "DETECTION-001: 해당 감지 로그를 찾을 수 없습니다.")
    })
    DetectionLogResponseDto.Detail detail(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            Integer logId);

    @Operation(
            summary = "감지 로그 최종 판정",
            description = """
                    감독관이 감지 로그의 최종 부정행위 여부를 판정합니다.
                    verdict 갱신 + DET 이력(DET_CFM 또는 DET_FPS) INSERT 가 같은 트랜잭션에서 수행됩니다.
                    정정 허용 — 한 번 판정 후에도 다시 호출 가능 (CONFIRMED ↔ FALSE_POSITIVE).
                    동일 verdict 로의 재판정은 no-op (이력 INSERT 안 함).
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "400", description = "COMMON-002: 입력값이 올바르지 않습니다."),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC),
            @ApiResponse(responseCode = "404", description = "DETECTION-001")
    })
    DetectionLogResponseDto.VerdictUpdated verdict(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            Integer logId,
            @Valid DetectionLogRequestDto.UpdateVerdict request);

    @Operation(
            summary = "감지 로그 상태 이력 조회",
            description = "감지 로그의 리뷰 상태 변경 이력을 최신순으로 반환합니다. " +
                    "code 는 DB raw 값 그대로 노출 (DET_PND/DET_CFM/DET_FPS)."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "성공"),
            @ApiResponse(responseCode = "401", description = AUTH_401_DESC),
            @ApiResponse(responseCode = "404", description = "DETECTION-001")
    })
    DetectionLogResponseDto.StatusHistory statusHistory(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            Integer logId);
}
