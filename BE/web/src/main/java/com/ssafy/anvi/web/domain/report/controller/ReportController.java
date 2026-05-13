package com.ssafy.anvi.web.domain.report.controller;

import com.ssafy.anvi.web.domain.report.controller.docs.ReportControllerDocs;
import com.ssafy.anvi.web.domain.report.dto.ReportResponseDto;
import com.ssafy.anvi.web.domain.report.service.ReportService;
import com.ssafy.anvi.web.global.security.principal.CustomUserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/web/exam")
@RequiredArgsConstructor
@Validated
public class ReportController implements ReportControllerDocs {

    private final ReportService reportService;

    @Override
    @PostMapping("/{examId}/report")
    public ReportResponseDto.Dispatched dispatch(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Integer examId) {
        return reportService.dispatch(principal.getUserId(), examId);
    }
}
