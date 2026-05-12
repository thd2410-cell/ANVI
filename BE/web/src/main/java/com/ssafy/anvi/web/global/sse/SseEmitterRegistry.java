package com.ssafy.anvi.web.global.sse;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

/**
 * 감독관 SSE 연결의 examId 기준 레지스트리.
 *
 * 멀티스레드 환경(HTTP 요청 스레드 + Redis 리스너 스레드 + @Scheduled ping 스레드)에서 안전.
 * 연결 종료(완료/타임아웃/에러) 시 자동 정리로 메모리 누수 방지.
 */
@Slf4j
@Component
public class SseEmitterRegistry {

    /** 10분 — JWT 만료(30분) 전에 브라우저가 재연결할 충분한 시간. */
    private static final long SSE_TIMEOUT = 10 * 60 * 1000L;

    /** 25초 — 일반 프록시/LB 의 idle timeout(30~60초) 보다 짧게 두어 keep-alive 확보. */
    private static final long PING_INTERVAL_MS = 25_000L;

    /** examId → 해당 시험을 감독 중인 감독관들의 SseEmitter 목록. */
    private final ConcurrentHashMap<Integer, CopyOnWriteArrayList<SseEmitter>> emitters = new ConcurrentHashMap<>();

    /** 새 SseEmitter 생성 후 registry에 등록 — 종료 시 자동 cleanup. */
    public SseEmitter register(Integer examId) {
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT);
        emitters.computeIfAbsent(examId, k -> new CopyOnWriteArrayList<>()).add(emitter);

        Runnable cleanup = () -> remove(examId, emitter);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(e -> cleanup.run());

        log.debug("[SSE] 감독관 연결 등록 examId={}", examId);
        return emitter;
    }

    /** examId 에 연결된 모든 감독관에게 이벤트 브로드캐스트. */
    public void broadcast(Integer examId, String eventName, Object data) {
        List<SseEmitter> list = emitters.get(examId);
        if (list == null || list.isEmpty()) return;     // 불필요 객체 생성 회피
        sendToAll(list, () -> SseEmitter.event().name(eventName).data(data));
    }

    /**
     * keep-alive ping — 25초마다 모든 emitter에 SSE comment 라인 송신.
     * 프록시/LB 의 유휴 타임아웃으로 연결이 끊기는 것을 방지.
     */
    @Scheduled(fixedDelay = PING_INTERVAL_MS)
    public void pingAll() {
        emitters.forEach((examId, list) -> {
            sendToAll(list, () -> SseEmitter.event().comment("ping"));
            // 송신 후 빈 리스트가 된 examId는 atomic 제거 — 메모리 누수 방지
            if (list.isEmpty()) emitters.remove(examId, list);
        });
    }

    // ============================================================ helper

    /**
     * emitter 마다 새 SseEventBuilder를 생성해 송신 — builder의 mutable 상태 재사용 회피.
     * 송신 실패한 emitter는 즉시 list 에서 제거.
     */
    private void sendToAll(List<SseEmitter> list, Supplier<SseEmitter.SseEventBuilder> eventSupplier) {
        List<SseEmitter> dead = new ArrayList<>();
        for (SseEmitter emitter : list) {
            try {
                emitter.send(eventSupplier.get());
            } catch (Exception e) {
                dead.add(emitter);
            }
        }
        if (!dead.isEmpty()) list.removeAll(dead);
    }

    private void remove(Integer examId, SseEmitter emitter) {
        List<SseEmitter> list = emitters.get(examId);
        if (list != null) {
            list.remove(emitter);
            log.debug("[SSE] 감독관 연결 해제 examId={}", examId);
        }
    }
}
