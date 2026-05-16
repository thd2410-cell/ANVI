package com.ssafy.anvi.app.domain.exam.service;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

public interface ExamSseService {
    SseEmitter subscribe(Integer authenticatedExamId, Integer requestedExamId);
}
