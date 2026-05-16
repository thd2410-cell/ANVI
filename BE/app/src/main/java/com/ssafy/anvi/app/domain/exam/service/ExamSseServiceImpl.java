package com.ssafy.anvi.app.domain.exam.service;

import com.ssafy.anvi.app.domain.exam.entity.ExamStatus;
import com.ssafy.anvi.app.domain.exam.repository.ExamStatusRepository;
import com.ssafy.anvi.app.global.exception.BusinessException;
import com.ssafy.anvi.app.global.exception.ErrorCode;
import com.ssafy.anvi.app.global.sse.SseEmitterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExamSseServiceImpl implements ExamSseService {
    private final SseEmitterRegistry registry;
    private final ExamStatusRepository examStatusRepository;

    @Override
    public SseEmitter subscribe(Integer authenticatedExamId, Integer requestedExamId) {
        if (!Objects.equals(authenticatedExamId, requestedExamId)) {
            throw new BusinessException(ErrorCode.AUTH_FORBIDDEN);
        }

        SseEmitter emitter = registry.register(requestedExamId);

        String currentStatus = examStatusRepository
                .findTopByExamIdOrderByChangedAtDesc(requestedExamId)
                .map(ExamStatus::getCode)
                .orElse("UNKNOWN");

        try {
            emitter.send(SseEmitter.event()
                    .reconnectTime(3000L)
                    .name("CONNECTED")
                    .data(Map.of(
                            "examId", requestedExamId,
                            "examStatus", currentStatus
                    )));
        } catch(IOException e) {
            log.error("[SSE] 초기 이벤트 전송 실패 examId={}", requestedExamId, e);
            emitter.completeWithError(e);
        }

        return emitter;
    }
}
