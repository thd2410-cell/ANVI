package com.ssafy.anvi.app.domain.exam.controller;

import com.ssafy.anvi.app.domain.exam.controller.docs.ExamSseControllerDocs;
import com.ssafy.anvi.app.domain.exam.service.ExamSseService;
import com.ssafy.anvi.app.global.security.jwt.CurrentUser;
import com.ssafy.anvi.app.global.security.jwt.CustomUserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Slf4j
@RestController
@RequestMapping("/api/v1/app/exam")
@RequiredArgsConstructor
public class ExamSseController implements ExamSseControllerDocs {
    private final ExamSseService examSseService;

    @Override
    @GetMapping(value = "/{examId}/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribe(
            @CurrentUser CustomUserPrincipal principal,
            @PathVariable Integer examId) {

        SseEmitter response = examSseService.subscribe(principal.getExamId(), examId);
        return response;
    }
}
