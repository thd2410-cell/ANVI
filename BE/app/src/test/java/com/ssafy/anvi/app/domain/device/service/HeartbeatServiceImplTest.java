package com.ssafy.anvi.app.domain.device.service;

import com.ssafy.anvi.app.domain.device.entity.ExamineeDevice;
import com.ssafy.anvi.app.domain.device.repository.ExamineeDeviceRepository;
import com.ssafy.anvi.app.domain.exam.entity.Examinee;
import com.ssafy.anvi.app.global.exception.BusinessException;
import com.ssafy.anvi.app.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.Optional;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class HeartbeatServiceImplTest {

    @Mock ExamineeDeviceRepository deviceRepository;
    @SuppressWarnings("unchecked") @Mock RedisTemplate<String, Object> redisTemplate;
    @SuppressWarnings("unchecked") @Mock ValueOperations<String, Object> valueOperations;

    @InjectMocks HeartbeatServiceImpl heartbeatService;

    private static final Integer EXAMINEE_ID = 1;
    private static final Integer OTHER_EXAMINEE_ID = 2;
    private static final Integer DEVICE_ID = 42;
    private static final Integer EXAM_ID = 7;

    private ExamineeDevice mockDevice;
    private Examinee mockExaminee;

    @BeforeEach
    void setUp() {
        mockDevice = mock(ExamineeDevice.class);
        mockExaminee = mock(Examinee.class);
    }

    @Test
    @DisplayName("정상 요청 시 Redis에 heartbeat:{examId}:{deviceId} 키가 60초 TTL로 저장된다.")
    void heartbeat_ValidDevice_SetsRedisKeyWithTTL() {
        // given
        given(deviceRepository.findById(DEVICE_ID)).willReturn(Optional.of(mockDevice));
        given(mockDevice.getExaminee()).willReturn(mockExaminee);
        given(mockExaminee.getId()).willReturn(EXAMINEE_ID);
        given(mockExaminee.getExamId()).willReturn(EXAM_ID);
        given(redisTemplate.opsForValue()).willReturn(valueOperations);

        // when
        heartbeatService.heartbeat(EXAMINEE_ID, DEVICE_ID);

        // then
        verify(valueOperations).set(
                eq("heartbeat:" + EXAM_ID + ":" + DEVICE_ID),
                eq("1"),
                eq(60L),
                eq(TimeUnit.SECONDS)
        );
        verify(mockDevice).updateLastHeartbeat(any());
    }

    @Test
    @DisplayName("존재하지 않는 deviceId로 heartbeat 시 DEVICE_NOT_FOUND 예외가 발생한다.")
    void heartbeat_DeviceNotFound_ThrowsDEVICE_NOT_FOUND() {
        // given
        given(deviceRepository.findById(DEVICE_ID)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> heartbeatService.heartbeat(EXAMINEE_ID, DEVICE_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.DEVICE_NOT_FOUND);
    }

    @Test
    @DisplayName("다른 응시자의 기기로 heartbeat 시 AUTH_FORBIDDEN 예외가 발생한다.")
    void heartbeat_DeviceOwnedByOtherExaminee_ThrowsAUTH_FORBIDDEN() {
        // given
        given(deviceRepository.findById(DEVICE_ID)).willReturn(Optional.of(mockDevice));
        given(mockDevice.getExaminee()).willReturn(mockExaminee);
        given(mockExaminee.getId()).willReturn(OTHER_EXAMINEE_ID);

        // when & then
        assertThatThrownBy(() -> heartbeatService.heartbeat(EXAMINEE_ID, DEVICE_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.AUTH_FORBIDDEN);
    }
}
