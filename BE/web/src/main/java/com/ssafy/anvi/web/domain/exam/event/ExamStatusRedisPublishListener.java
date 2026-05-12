package com.ssafy.anvi.web.domain.exam.event;

import com.ssafy.anvi.web.domain.exam.type.ExamStatusCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Map;

/**
 * 시험 상태 전이 이벤트를 Redis 채널로 발행하는 listener.
 *
 * AFTER_COMMIT으로 수신해, 원본 트랜잭션(ExamService.changeStatus) 커밋 후에만 publish한다.
 * 트랜잭션 롤백 시 publish도 일어나지 않으므로 false alert가 방지된다.
 *
 * REQUIRES_NEW: AFTER_COMMIT 시점엔 원본 트랜잭션이 이미 커밋되어 join할 트랜잭션이 없으므로,
 * Spring 6의 RestrictedTransactionalEventListenerFactory 요건상 새 트랜잭션을 열어야 한다.
 * (Redis publish 자체는 DB 트랜잭션이 필요 없지만, listener 메서드의 트랜잭션 컨텍스트 요건을 만족시키기 위함.)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExamStatusRedisPublishListener {

    private final RedisTemplate<String, Object> redisTemplate;

    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onExamStatusChanged(ExamStatusChangedEvent event) {
        String channel = resolveChannel(event.targetStatus());
        if (channel == null) return;

        redisTemplate.convertAndSend(channel, Map.of(
                "type", channel,
                "examId", event.examId()
        ));

        log.info("[Redis] 시험 이벤트 발행 channel={}, examId={}", channel, event.examId());
    }

    private String resolveChannel(ExamStatusCode target) {
        return switch (target) {
            case IN_PROGRESS -> "EXAM_STARTED";
            case COMPLETED -> "EXAM_COMPLETED";
            case CANCELLED -> "EXAM_CANCELLED";
            default -> null;
        };
    }
}
