package com.ssafy.anvi.web.domain.exam.controller;

import com.ssafy.anvi.web.domain.exam.controller.docs.ExamControllerDocs;
import com.ssafy.anvi.web.domain.exam.dto.ExamRequestDto;
import com.ssafy.anvi.web.domain.exam.dto.ExamResponseDto;
import com.ssafy.anvi.web.domain.exam.service.ExamService;
import com.ssafy.anvi.web.global.security.principal.CustomUserPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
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

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/web/exam")
@RequiredArgsConstructor
@Validated
public class ExamController implements ExamControllerDocs {

    private final ExamService examService;

    @Override
    @PostMapping
    public ExamResponseDto.Created create(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @Valid @RequestBody ExamRequestDto.Create request) {
        return examService.createExam(principal.getUserId(), request);
    }

    @Override
    @GetMapping("/calendar")
    public ExamResponseDto.Calendar calendar(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @RequestParam
            @Pattern(regexp = "^\\d{4}-(0[1-9]|1[0-2])$",
                    message = "yearMonth 형식은 YYYY-MM 입니다.") String yearMonth) {
        return examService.getCalendar(principal.getUserId(), yearMonth);
    }

    @Override
    @GetMapping("/by-date")
    public ExamResponseDto.ExamList byDate(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "page는 0 이상이어야 합니다.") int page,
            @RequestParam(defaultValue = "1")
            @Min(value = 1, message = "size는 1 이상이어야 합니다.")
            @Max(value = 50, message = "size는 50 이하여야 합니다.") int size) {
        return examService.listByDate(principal.getUserId(), date, page, size);
    }

    @Override
    @GetMapping
    public ExamResponseDto.ExamCursorList list(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @RequestParam(required = false) List<String> status,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20")
            @Min(value = 1, message = "limit은 1 이상이어야 합니다.")
            @Max(value = 50, message = "limit은 50 이하여야 합니다.") int limit) {
        return examService.listCursor(principal.getUserId(), status, cursor, limit);
    }

    @Override
    @GetMapping("/{examId}")
    public ExamResponseDto.Detail detail(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Integer examId) {
        return examService.getExamDetail(principal.getUserId(), examId);
    }

    @Override
    @PatchMapping("/{examId}")
    public ExamResponseDto.Updated update(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Integer examId,
            @Valid @RequestBody ExamRequestDto.Update request) {
        return examService.updateExam(principal.getUserId(), examId, request);
    }

    @Override
    @DeleteMapping("/{examId}")
    public ExamResponseDto.Message delete(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Integer examId) {
        return examService.deleteExam(principal.getUserId(), examId);
    }

    @Override
    @PostMapping("/{examId}/status")
    public ExamResponseDto.StatusChanged changeStatus(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Integer examId,
            @Valid @RequestBody ExamRequestDto.ChangeStatus request) {
        return examService.changeStatus(principal.getUserId(), examId, request);
    }

    @Override
    @GetMapping("/{examId}/status/history")
    public ExamResponseDto.StatusHistory statusHistory(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Integer examId) {
        return examService.getStatusHistory(principal.getUserId(), examId);
    }

    @Override
    @GetMapping("/{examId}/dashboard")
    public ExamResponseDto.Dashboard dashboard(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Integer examId) {
        return examService.dashboard(principal.getUserId(), examId);
    }
}
