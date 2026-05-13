package com.ssafy.anvi.web.domain.exam.service;

import com.ssafy.anvi.web.domain.exam.entity.Exam;
import com.ssafy.anvi.web.domain.exam.repository.ExamRepository;
import com.ssafy.anvi.web.global.exception.BusinessException;
import com.ssafy.anvi.web.global.exception.ErrorCode;
import com.ssafy.anvi.web.global.sse.SseEmitterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;

/**
 * 감독관 SSE 구독 서비스.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExamSseService {

    private final ExamRepository examRepository;
    private final SseEmitterRegistry registry;

    /**
     * 감독관 SSE 구독.
     * 1. 시험 소유권 검증(불일치 시 EXAM_NOT_FOUND 통일 — 정보 노출 방지)
     * 2. SseEmitter 생성 + Registry 등록
     * 3. 연결 확인용 CONNECTED 초기 이벤트 송신
     */
    public SseEmitter subscribe(Integer proctorId, Integer examId) {
        loadExamOwned(proctorId, examId);

        SseEmitter emitter = registry.register(examId);
        sendConnectedEvent(emitter, examId);
        return emitter;
    }

    // ==================================================================== helpers

    /**
     * 시험 조회 + 소유권 검증.
     * TODO(future): 동일 검증이 여러 Service에서 반복되면 ExamOwnershipVerifier 컴포넌트로 승격.
     *               지금은 ExamService.loadExamOwned와 동일 패턴을 복제 유지.
     */
    private Exam loadExamOwned(Integer proctorId, Integer examId) {
        Exam exam = examRepository.findByIdAndDeletedFalse(examId)
                .orElseThrow(() -> new BusinessException(ErrorCode.EXAM_NOT_FOUND));
        if (!Objects.equals(exam.getProctor().getId(), proctorId)) {
            throw new BusinessException(ErrorCode.EXAM_NOT_FOUND);
        }
        return exam;
    }

    /**
     * 연결 확인용 초기 이벤트 송신 — 빈 응답 시 EventSource가 끊김으로 오인 방지.
     * payload에 type 포함(FE 파서 단순화) + serverTime 포함(디버깅/시계 차 확인).
     */
    private void sendConnectedEvent(SseEmitter emitter, Integer examId) {
        try {
            emitter.send(SseEmitter.event()
                    .name("CONNECTED")
                    .data(Map.of(
                            "type", "CONNECTED",
                            "examId", examId,
                            "serverTime", LocalDateTime.now().toString(),
                            "message", "SSE 연결 성공"
                    )));
        } catch (IOException e) {
            log.error("[SSE] 초기 이벤트 전송 실패 examId={}", examId, e);
            emitter.completeWithError(e);
        }
    }
}
