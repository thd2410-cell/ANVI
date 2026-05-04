package com.ssafy.anvi.web.domain.detection.controller;

import com.ssafy.anvi.web.domain.detection.controller.docs.DetectionLogControllerDocs;
import com.ssafy.anvi.web.domain.detection.dto.DetectionLogRequestDto;
import com.ssafy.anvi.web.domain.detection.dto.DetectionLogResponseDto;
import com.ssafy.anvi.web.domain.detection.service.DetectionLogService;
import com.ssafy.anvi.web.global.security.principal.CustomUserPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/web/detection-log")
@RequiredArgsConstructor
@Validated
public class DetectionLogController implements DetectionLogControllerDocs {

    private final DetectionLogService detectionLogService;

    @Override
    @GetMapping
    public DetectionLogResponseDto.LogList list(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @RequestParam(required = false) Integer examineeId,
            @RequestParam(required = false) Integer examId,
            @RequestParam(required = false) String detectionType,
            @RequestParam(required = false) String verdict,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "page는 0 이상이어야 합니다.") int page,
            @RequestParam(defaultValue = "20")
            @Min(value = 1, message = "size는 1 이상이어야 합니다.")
            @Max(value = 100, message = "size는 100 이하여야 합니다.") int size) {
        return detectionLogService.list(
                principal.getUserId(), examineeId, examId, detectionType, verdict, page, size);
    }

    @Override
    @GetMapping("/{logId}")
    public DetectionLogResponseDto.Detail detail(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Integer logId) {
        return detectionLogService.detail(principal.getUserId(), logId);
    }

    @Override
    @PatchMapping("/{logId}/verdict")
    public DetectionLogResponseDto.VerdictUpdated verdict(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Integer logId,
            @Valid @RequestBody DetectionLogRequestDto.UpdateVerdict request) {
        return detectionLogService.updateVerdict(principal.getUserId(), logId, request);
    }

    @Override
    @GetMapping("/{logId}/status/history")
    public DetectionLogResponseDto.StatusHistory statusHistory(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Integer logId) {
        return detectionLogService.statusHistory(principal.getUserId(), logId);
    }
}
