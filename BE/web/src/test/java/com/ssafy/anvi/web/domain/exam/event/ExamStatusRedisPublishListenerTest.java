package com.ssafy.anvi.web.domain.exam.event;

import com.ssafy.anvi.web.domain.exam.type.ExamStatusCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;

import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ExamStatusRedisPublishListenerTest {

    @SuppressWarnings("unchecked")
    @Mock private RedisTemplate<String, Object> redisTemplate;

    @InjectMocks
    private ExamStatusRedisPublishListener listener;

    private static final Integer EXAM_ID = 7;

    // ============================================================ 정상 채널 매핑

    @Test
    @DisplayName("IN_PROGRESS → EXAM_STARTED 채널로 publish + payload {type, examId} 정확.")
    void onExamStatusChanged_InProgress_PublishesExamStarted() {
        listener.onExamStatusChanged(new ExamStatusChangedEvent(EXAM_ID, ExamStatusCode.IN_PROGRESS));

        verify(redisTemplate, times(1))
                .convertAndSend(eq("EXAM_STARTED"), eq(Map.of("type", "EXAM_STARTED", "examId", EXAM_ID)));
    }

    @Test
    @DisplayName("COMPLETED → EXAM_COMPLETED 채널로 publish + payload {type, examId} 정확.")
    void onExamStatusChanged_Completed_PublishesExamCompleted() {
        listener.onExamStatusChanged(new ExamStatusChangedEvent(EXAM_ID, ExamStatusCode.COMPLETED));

        verify(redisTemplate, times(1))
                .convertAndSend(eq("EXAM_COMPLETED"), eq(Map.of("type", "EXAM_COMPLETED", "examId", EXAM_ID)));
    }

    @Test
    @DisplayName("CANCELLED → EXAM_CANCELLED 채널로 publish + payload {type, examId} 정확.")
    void onExamStatusChanged_Cancelled_PublishesExamCancelled() {
        listener.onExamStatusChanged(new ExamStatusChangedEvent(EXAM_ID, ExamStatusCode.CANCELLED));

        verify(redisTemplate, times(1))
                .convertAndSend(eq("EXAM_CANCELLED"), eq(Map.of("type", "EXAM_CANCELLED", "examId", EXAM_ID)));
    }

    // ============================================================ skip 케이스

    @Test
    @DisplayName("SCHEDULED 등 채널 매핑이 없는 상태는 publish 미수행 (skip).")
    void onExamStatusChanged_ScheduledOrUnmapped_DoesNotPublish() {
        listener.onExamStatusChanged(new ExamStatusChangedEvent(EXAM_ID, ExamStatusCode.SCHEDULED));

        verify(redisTemplate, never()).convertAndSend(any(), any());
    }
}
