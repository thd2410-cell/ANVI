package com.ssafy.anvi.web.domain.exam.controller;

import com.ssafy.anvi.web.domain.exam.controller.docs.ExamSseControllerDocs;
import com.ssafy.anvi.web.domain.exam.service.ExamSseService;
import com.ssafy.anvi.web.global.security.principal.CustomUserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 감독관용 SSE 스트림 컨트롤러.
 * SSE 컨트롤러는 SseEmitter를 직접 반환한다 — ResponseEntity<SseEmitter>로 감싸지 않는다.
 * (GlobalResponseHandler.supports()의 SseEmitter 분기를 우회하지 않기 위함)
 */
@RestController
@RequestMapping("/api/v1/web/exam")
@RequiredArgsConstructor
public class ExamSseController implements ExamSseControllerDocs {

    private final ExamSseService examSseService;

    @Override
    @GetMapping(value = "/{examId}/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribe(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Integer examId) {
        return examSseService.subscribe(principal.getUserId(), examId);
    }
}
