package com.ssafy.anvi.app.global.redis;

import com.ssafy.anvi.app.domain.device.entity.ExamineeDeviceStatus;
import com.ssafy.anvi.app.domain.device.repository.ExamineeDeviceStatusRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.core.RedisTemplate;

import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class HeartbeatExpiryListenerTest {

    @Mock ExamineeDeviceStatusRepository deviceStatusRepository;
    @SuppressWarnings("unchecked") @Mock RedisTemplate<String, Object> redisTemplate;

    @InjectMocks HeartbeatExpiryListener listener;

    @Test
    @DisplayName("heartbeat 키 만료 시 DISCONNECTED 상태가 저장되고 EXAMINEE_DISCONNECTED 이벤트가 발행된다.")
    void onMessage_HeartbeatKey_SavesDisconnectedAndPublishes() {
        // given
        Message message = mock(Message.class);
        given(message.getBody()).willReturn("heartbeat:7:42".getBytes());

        // when
        listener.onMessage(message, null);

        // then
        verify(deviceStatusRepository).save(any(ExamineeDeviceStatus.class));
        verify(redisTemplate).convertAndSend(eq("EXAMINEE_DISCONNECTED"), any(Map.class));
    }

    @Test
    @DisplayName("heartbeat 접두사가 없는 키는 DB 저장과 Redis 발행 없이 무시된다.")
    void onMessage_NonHeartbeatKey_Ignored() {
        // given
        Message message = mock(Message.class);
        given(message.getBody()).willReturn("session:7:42".getBytes());

        // when
        listener.onMessage(message, null);

        // then
        verify(deviceStatusRepository, never()).save(any());
        verify(redisTemplate, never()).convertAndSend(any(), any());
    }

    @Test
    @DisplayName("파트가 3개가 아닌 잘못된 형식의 키는 무시된다.")
    void onMessage_MalformedKey_Ignored() {
        // given
        Message message = mock(Message.class);
        given(message.getBody()).willReturn("heartbeat:7".getBytes());

        // when
        listener.onMessage(message, null);

        // then
        verify(deviceStatusRepository, never()).save(any());
        verify(redisTemplate, never()).convertAndSend(any(), any());
    }

    @Test
    @DisplayName("이미 DEV_CMP 상태인 기기의 TTL 만료 이벤트는 무시된다.")
    void onMessage_AlreadyCompleted_Skips() {
        // given
        Message message = mock(Message.class);
        given(message.getBody()).willReturn("heartbeat:7:42".getBytes());
        ExamineeDeviceStatus latest = mock(ExamineeDeviceStatus.class);
        given(deviceStatusRepository.findTopByDeviceIdOrderByChangedAtDesc(42))
                .willReturn(Optional.of(latest));
        given(latest.getCode()).willReturn("DEV_CMP");

        // when
        listener.onMessage(message, null);

        // then: 추가 INSERT 와 Redis publish 모두 일어나지 않음
        verify(deviceStatusRepository, never()).save(any(ExamineeDeviceStatus.class));
        verify(redisTemplate, never()).convertAndSend(any(String.class), any(Map.class));
    }

    @Test
    @DisplayName("이미 DEV_DIS 상태인 기기의 TTL 만료 이벤트는 무시된다.")
    void onMessage_AlreadyDisconnected_Skips() {
        // given
        Message message = mock(Message.class);
        given(message.getBody()).willReturn("heartbeat:7:42".getBytes());
        ExamineeDeviceStatus latest = mock(ExamineeDeviceStatus.class);
        given(deviceStatusRepository.findTopByDeviceIdOrderByChangedAtDesc(42))
                .willReturn(Optional.of(latest));
        given(latest.getCode()).willReturn("DEV_DIS");

        // when
        listener.onMessage(message, null);

        // then: 추가 INSERT 와 Redis publish 모두 일어나지 않음
        verify(deviceStatusRepository, never()).save(any(ExamineeDeviceStatus.class));
        verify(redisTemplate, never()).convertAndSend(any(String.class), any(Map.class));
    }
}
