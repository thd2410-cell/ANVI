package com.ssafy.anvi.web.domain.examinee.controller;

import com.ssafy.anvi.web.domain.examinee.controller.docs.ExamineeControllerDocs;
import com.ssafy.anvi.web.domain.examinee.dto.ExamineeRequestDto;
import com.ssafy.anvi.web.domain.examinee.dto.ExamineeResponseDto;
import com.ssafy.anvi.web.domain.examinee.service.ExamineeService;
import com.ssafy.anvi.web.global.security.principal.CustomUserPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/web")
@RequiredArgsConstructor
@Validated
public class ExamineeController implements ExamineeControllerDocs {

    private final ExamineeService examineeService;

    @Override
    @PostMapping("/exam/{examId}/examinee")
    public ExamineeResponseDto.Created register(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Integer examId,
            @Valid @RequestBody ExamineeRequestDto.Register request) {
        return examineeService.register(principal.getUserId(), examId, request);
    }

    @Override
    @GetMapping("/exam/{examId}/examinee")
    public ExamineeResponseDto.ExamineeList list(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Integer examId,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "page는 0 이상이어야 합니다.") int page,
            @RequestParam(defaultValue = "20")
            @Min(value = 1, message = "size는 1 이상이어야 합니다.")
            @Max(value = 100, message = "size는 100 이하여야 합니다.") int size) {
        return examineeService.list(principal.getUserId(), examId, page, size);
    }

    @Override
    @GetMapping("/examinee/{examineeId}/dashboard")
    public ExamineeResponseDto.Dashboard dashboard(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Integer examineeId) {
        return examineeService.dashboard(principal.getUserId(), examineeId);
    }

    @Override
    @GetMapping("/examinee/{examineeId}")
    public ExamineeResponseDto.Detail detail(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Integer examineeId) {
        return examineeService.detail(principal.getUserId(), examineeId);
    }

    @Override
    @PatchMapping("/examinee/{examineeId}")
    public ExamineeResponseDto.Updated update(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Integer examineeId,
            @Valid @RequestBody ExamineeRequestDto.Update request) {
        return examineeService.update(principal.getUserId(), examineeId, request);
    }

    @Override
    @PostMapping("/examinee/{examineeId}/pin")
    public ExamineeResponseDto.PinReissued reissuePin(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Integer examineeId) {
        return examineeService.reissuePin(principal.getUserId(), examineeId);
    }

    @Override
    @DeleteMapping("/examinee/{examineeId}")
    public ExamineeResponseDto.Message delete(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Integer examineeId) {
        return examineeService.delete(principal.getUserId(), examineeId);
    }

    @Override
    @GetMapping("/examinee/{examineeId}/status/history")
    public ExamineeResponseDto.StatusHistory statusHistory(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Integer examineeId) {
        return examineeService.statusHistory(principal.getUserId(), examineeId);
    }
}
