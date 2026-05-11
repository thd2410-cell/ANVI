package com.ssafy.anvi.app.global.sse;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Slf4j
@Component
public class SseEmitterRegistry {
    private static final long SSE_TIMEOUT = 10 * 60 * 1000L;

    private final ConcurrentHashMap<Integer, CopyOnWriteArrayList<SseEmitter>> emitters = new ConcurrentHashMap<>();

    public SseEmitter register(Integer examId) {
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT);
        emitters.computeIfAbsent(examId, k -> new CopyOnWriteArrayList<>()).add(emitter);

        // 연결 종료(완료/타임아웃/에러) 시 자동 제거 - 메모리 누수 방지
        Runnable cleanup = () -> remove(examId, emitter);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(e -> cleanup.run());

        log.debug("[SSE] 응시자 연결 등록 examId={}", examId);
        return emitter;
    }

    public void broadcast(Integer examId, String eventName, Object data) {
        List<SseEmitter> examEmitters = emitters.getOrDefault(examId, new CopyOnWriteArrayList<>());
        List<SseEmitter> dead = new ArrayList<>();

        for(SseEmitter emitter : examEmitters) {
            try {
                emitter.send(SseEmitter.event().name(eventName).data(data));
            } catch(Exception e) {
                log.warn("[SSE] 응시자 전송 실패, 연결 제거 examId={}", examId);
                dead.add(emitter);
            }
        }

        examEmitters.removeAll(dead);
    }

    // 25초의 이유:  일반적으로 가장 빠른 NAT 타임아웃 시간이 30초 => 거기서 안전하게 -5초를 하여 연결 유지
    @Scheduled(fixedRate = 25_000)
    public void sendKeepAlive() {
        emitters.forEach((examId, list) -> {
            List<SseEmitter> dead = new ArrayList<>();
            list.forEach(emitter -> {
                try {
                    emitter.send(SseEmitter.event().comment("keep-alive"));
                } catch(Exception e) {
                    dead.add(emitter);
                }
            });
            list.removeAll(dead);
        });
    }

    private void remove(Integer examId, SseEmitter emitter) {
        List<SseEmitter> list = emitters.get(examId);
        if(list != null) list.remove(emitter);
        log.debug("[SSE] 응시자 연결 해제 examId={}", examId);
    }
}
