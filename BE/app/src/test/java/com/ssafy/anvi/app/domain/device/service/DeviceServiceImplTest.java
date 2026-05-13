package com.ssafy.anvi.app.domain.device.service;

import com.ssafy.anvi.app.domain.device.dto.DeviceRequestDto;
import com.ssafy.anvi.app.domain.device.dto.DeviceResponseDto;
import com.ssafy.anvi.app.domain.device.entity.ExamineeDevice;
import com.ssafy.anvi.app.domain.device.entity.ExamineeDeviceStatus;
import com.ssafy.anvi.app.domain.device.entity.PrecheckResult;
import com.ssafy.anvi.app.domain.device.repository.ExamineeDeviceRepository;
import com.ssafy.anvi.app.domain.device.repository.ExamineeDeviceStatusRepository;
import com.ssafy.anvi.app.domain.exam.entity.Examinee;
import com.ssafy.anvi.app.domain.exam.entity.ExamineeStatus;
import com.ssafy.anvi.app.domain.exam.repository.ExamineeRepository;
import com.ssafy.anvi.app.domain.exam.repository.ExamineeStatusRepository;
import com.ssafy.anvi.app.global.exception.BusinessException;
import com.ssafy.anvi.app.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DeviceServiceImplTest {

    @Mock ExamineeRepository examineeRepository;
    @Mock ExamineeStatusRepository examineeStatusRepository;
    @Mock ExamineeDeviceRepository deviceRepository;
    @Mock ExamineeDeviceStatusRepository deviceStatusRepository;
    @Mock PrecheckService precheckService;
    @SuppressWarnings("unchecked")
    @Mock RedisTemplate<String, Object> redisTemplate;

    @InjectMocks DeviceServiceImpl deviceService;

    private static final Integer EXAMINEE_ID = 1;
    private static final Integer EXAM_ID = 7;
    private static final Integer DEVICE_ID = 42;

    private Examinee mockExaminee;
    private ExamineeDevice mockDevice;
    private PrecheckResult mockPrecheck;
    private ExamineeDeviceStatus mockDeviceStatus;

    @BeforeEach
    void setUp() {
        mockExaminee = mock(Examinee.class);
        mockDevice = mock(ExamineeDevice.class);
        mockPrecheck = mock(PrecheckResult.class);
        mockDeviceStatus = mock(ExamineeDeviceStatus.class);
    }

    // ====== register ======

    @Test
    void register_신규_기기_등록_성공() {
        DeviceRequestDto.Register request = new DeviceRequestDto.Register("Galaxy S24", "Android 14", "1.0.0", Map.of());

        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(mockExaminee));
        given(deviceRepository.findTopByExaminee_IdAndDeletedFalseOrderByCreatedAtDesc(EXAMINEE_ID)).willReturn(Optional.empty());
        given(deviceRepository.save(any())).willReturn(mockDevice);
        given(mockDevice.getId()).willReturn(DEVICE_ID);
        given(deviceStatusRepository.save(any())).willReturn(mockDeviceStatus);
        given(precheckService.createInitial(any())).willReturn(mockPrecheck);
        given(examineeStatusRepository.findTopByExamineeIdOrderByChangedAtDesc(EXAMINEE_ID)).willReturn(Optional.empty());
        given(mockPrecheck.getId()).willReturn(17);
        given(mockPrecheck.getCreatedAt()).willReturn(LocalDateTime.now());

        DeviceResponseDto.Register response = deviceService.register(EXAMINEE_ID, EXAM_ID, request);

        assertThat(response.deviceId()).isEqualTo(DEVICE_ID);
        assertThat(response.precheckId()).isEqualTo(17);
        assertThat(response.createdAt()).isNotNull();
    }

    @Test
    void register_재접속_기존_기기_재사용() {
        DeviceRequestDto.Register request = new DeviceRequestDto.Register("Galaxy S24", "Android 14", "1.0.0", Map.of());

        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(mockExaminee));
        given(deviceRepository.findTopByExaminee_IdAndDeletedFalseOrderByCreatedAtDesc(EXAMINEE_ID)).willReturn(Optional.of(mockDevice));
        given(mockDevice.getId()).willReturn(DEVICE_ID);
        given(deviceStatusRepository.save(any())).willReturn(mockDeviceStatus);
        given(precheckService.createInitial(any())).willReturn(mockPrecheck);
        given(examineeStatusRepository.findTopByExamineeIdOrderByChangedAtDesc(EXAMINEE_ID)).willReturn(Optional.empty());
        given(mockPrecheck.getId()).willReturn(17);
        given(mockPrecheck.getCreatedAt()).willReturn(LocalDateTime.now());

        deviceService.register(EXAMINEE_ID, EXAM_ID, request);

        verify(mockDevice).updateInfo("Galaxy S24", "Android 14", "1.0.0", Map.of());
    }

    @Test
    void register_응시자_없음_EXAMINEE_NOT_FOUND() {
        DeviceRequestDto.Register request = new DeviceRequestDto.Register("Galaxy S24", "Android 14", "1.0.0", Map.of());
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.empty());

        assertThatThrownBy(() -> deviceService.register(EXAMINEE_ID, EXAM_ID, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.EXAMINEE_NOT_FOUND));
    }

    // ====== updateAiDelegate ======

    @Test
    void updateAiDelegate_성공() {
        DeviceRequestDto.UpdateAiDelegate request = new DeviceRequestDto.UpdateAiDelegate("NPU");

        given(deviceRepository.findByIdAndDeletedFalse(DEVICE_ID)).willReturn(Optional.of(mockDevice));
        given(mockDevice.getExaminee()).willReturn(mockExaminee);
        given(mockExaminee.getId()).willReturn(EXAMINEE_ID);
        given(mockDevice.getId()).willReturn(DEVICE_ID);
        given(mockDevice.getAiDelegate()).willReturn("NPU");

        DeviceResponseDto.AiDelegate response = deviceService.updateAiDelegate(EXAMINEE_ID, DEVICE_ID, request);

        verify(mockDevice).updateAiDelegate("NPU");
        assertThat(response.deviceId()).isEqualTo(DEVICE_ID);
        assertThat(response.aiDelegate()).isEqualTo("NPU");
    }

    @Test
    void updateAiDelegate_기기_없음_DEVICE_NOT_FOUND() {
        DeviceRequestDto.UpdateAiDelegate request = new DeviceRequestDto.UpdateAiDelegate("GPU");
        given(deviceRepository.findByIdAndDeletedFalse(DEVICE_ID)).willReturn(Optional.empty());

        assertThatThrownBy(() -> deviceService.updateAiDelegate(EXAMINEE_ID, DEVICE_ID, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.DEVICE_NOT_FOUND));
    }

    @Test
    void updateAiDelegate_타인_기기_AUTH_FORBIDDEN() {
        DeviceRequestDto.UpdateAiDelegate request = new DeviceRequestDto.UpdateAiDelegate("CPU");
        Examinee differentOwner = mock(Examinee.class);

        given(deviceRepository.findByIdAndDeletedFalse(DEVICE_ID)).willReturn(Optional.of(mockDevice));
        given(mockDevice.getExaminee()).willReturn(differentOwner);
        given(differentOwner.getId()).willReturn(999);

        assertThatThrownBy(() -> deviceService.updateAiDelegate(EXAMINEE_ID, DEVICE_ID, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.AUTH_FORBIDDEN));
    }

    // ====== updateStatus ======

    @Test
    void updateStatus_CONNECTED_to_PAUSED_Redis_PAUSED_이벤트_발행() {
        given(deviceRepository.findByIdAndDeletedFalse(DEVICE_ID)).willReturn(Optional.of(mockDevice));
        given(mockDevice.getExaminee()).willReturn(mockExaminee);
        given(mockExaminee.getId()).willReturn(EXAMINEE_ID);
        given(mockExaminee.getExamId()).willReturn(EXAM_ID);
        given(mockDevice.getId()).willReturn(DEVICE_ID);
        given(deviceStatusRepository.findTopByDeviceIdOrderByChangedAtDesc(DEVICE_ID)).willReturn(Optional.of(mockDeviceStatus));
        given(mockDeviceStatus.getCode()).willReturn("DEV_CON");
        given(deviceStatusRepository.save(any())).willReturn(mockDeviceStatus);
        given(mockDeviceStatus.getChangedAt()).willReturn(LocalDateTime.now());

        DeviceResponseDto.StatusChanged response = deviceService.updateStatus(
                EXAMINEE_ID, DEVICE_ID, new DeviceRequestDto.UpdateStatus("DEV_PAU"));

        verify(redisTemplate).convertAndSend(eq("EXAMINEE_PAUSED"), any());
        assertThat(response.previousCode()).isEqualTo("DEV_CON");
        assertThat(response.currentCode()).isEqualTo("DEV_PAU");
    }

    @Test
    void updateStatus_CONNECTED_to_DISCONNECTED_Redis_DISCONNECTED_이벤트_발행() {
        given(deviceRepository.findByIdAndDeletedFalse(DEVICE_ID)).willReturn(Optional.of(mockDevice));
        given(mockDevice.getExaminee()).willReturn(mockExaminee);
        given(mockExaminee.getId()).willReturn(EXAMINEE_ID);
        given(mockExaminee.getExamId()).willReturn(EXAM_ID);
        given(mockDevice.getId()).willReturn(DEVICE_ID);
        given(deviceStatusRepository.findTopByDeviceIdOrderByChangedAtDesc(DEVICE_ID)).willReturn(Optional.of(mockDeviceStatus));
        given(mockDeviceStatus.getCode()).willReturn("DEV_CON");
        given(deviceStatusRepository.save(any())).willReturn(mockDeviceStatus);
        given(mockDeviceStatus.getChangedAt()).willReturn(LocalDateTime.now());

        DeviceResponseDto.StatusChanged response = deviceService.updateStatus(
                EXAMINEE_ID, DEVICE_ID, new DeviceRequestDto.UpdateStatus("DEV_DIS"));

        verify(redisTemplate).convertAndSend(eq("EXAMINEE_DISCONNECTED"), any());
        assertThat(response.previousCode()).isEqualTo("DEV_CON");
        assertThat(response.currentCode()).isEqualTo("DEV_DIS");
    }

    @Test
    void updateStatus_CONNECTED_to_COMPLETED_Redis_DISCONNECTED_이벤트_발행() {
        given(deviceRepository.findByIdAndDeletedFalse(DEVICE_ID)).willReturn(Optional.of(mockDevice));
        given(mockDevice.getExaminee()).willReturn(mockExaminee);
        given(mockExaminee.getId()).willReturn(EXAMINEE_ID);
        given(mockExaminee.getExamId()).willReturn(EXAM_ID);
        given(mockDevice.getId()).willReturn(DEVICE_ID);
        given(deviceStatusRepository.findTopByDeviceIdOrderByChangedAtDesc(DEVICE_ID)).willReturn(Optional.of(mockDeviceStatus));
        given(mockDeviceStatus.getCode()).willReturn("DEV_CON");
        given(deviceStatusRepository.save(any())).willReturn(mockDeviceStatus);
        given(mockDeviceStatus.getChangedAt()).willReturn(LocalDateTime.now());

        DeviceResponseDto.StatusChanged response = deviceService.updateStatus(
                EXAMINEE_ID, DEVICE_ID, new DeviceRequestDto.UpdateStatus("DEV_CMP"));

        verify(redisTemplate).convertAndSend(eq("EXAMINEE_DISCONNECTED"), any());
        assertThat(response.previousCode()).isEqualTo("DEV_CON");
        assertThat(response.currentCode()).isEqualTo("DEV_CMP");
    }

    @Test
    void updateStatus_허용되지_않는_코드_DEVICE_INVALID_STATUS_CODE() {
        Examinee mockOwner = mock(Examinee.class);
        given(deviceRepository.findByIdAndDeletedFalse(DEVICE_ID)).willReturn(Optional.of(mockDevice));
        given(mockDevice.getExaminee()).willReturn(mockOwner);
        given(mockOwner.getId()).willReturn(EXAMINEE_ID);

        assertThatThrownBy(() -> deviceService.updateStatus(
                EXAMINEE_ID, DEVICE_ID, new DeviceRequestDto.UpdateStatus("DEV_XXX")))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.DEVICE_INVALID_STATUS_CODE));
    }

    @Test
    void updateStatus_불가_전이_COMPLETED_to_CONNECTED_DEVICE_INVALID_STATUS_TRANSITION() {
        Examinee mockOwner = mock(Examinee.class);
        given(deviceRepository.findByIdAndDeletedFalse(DEVICE_ID)).willReturn(Optional.of(mockDevice));
        given(mockDevice.getExaminee()).willReturn(mockOwner);
        given(mockOwner.getId()).willReturn(EXAMINEE_ID);
        given(deviceStatusRepository.findTopByDeviceIdOrderByChangedAtDesc(DEVICE_ID)).willReturn(Optional.of(mockDeviceStatus));
        given(mockDeviceStatus.getCode()).willReturn("DEV_CMP");

        assertThatThrownBy(() -> deviceService.updateStatus(
                EXAMINEE_ID, DEVICE_ID, new DeviceRequestDto.UpdateStatus("DEV_CON")))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.DEVICE_INVALID_STATUS_TRANSITION));
    }

    @Test
    void updateStatus_DEV_CMP_TKR_CON_응시자_TKR_CMP_자동_전이() {
        // Given: 기기 = DEV_CON, 응시자 = TKR_CON
        ExamineeStatus mockExamineeStatus = mock(ExamineeStatus.class);
        given(deviceRepository.findByIdAndDeletedFalse(DEVICE_ID)).willReturn(Optional.of(mockDevice));
        given(mockDevice.getExaminee()).willReturn(mockExaminee);
        given(mockExaminee.getId()).willReturn(EXAMINEE_ID);
        given(mockExaminee.getExamId()).willReturn(EXAM_ID);
        given(mockDevice.getId()).willReturn(DEVICE_ID);
        given(deviceStatusRepository.findTopByDeviceIdOrderByChangedAtDesc(DEVICE_ID))
                .willReturn(Optional.of(mockDeviceStatus));
        given(mockDeviceStatus.getCode()).willReturn("DEV_CON");
        given(deviceStatusRepository.save(any())).willReturn(mockDeviceStatus);
        given(mockDeviceStatus.getChangedAt()).willReturn(LocalDateTime.now());

        given(examineeStatusRepository.findTopByExamineeIdOrderByChangedAtDesc(EXAMINEE_ID))
                .willReturn(Optional.of(mockExamineeStatus));
        given(mockExamineeStatus.getCode()).willReturn("TKR_CON");

        // When
        deviceService.updateStatus(
                EXAMINEE_ID, DEVICE_ID, new DeviceRequestDto.UpdateStatus("DEV_CMP"));

        // Then: examineeStatus 에 TKR_CMP 1건 INSERT
        ArgumentCaptor<ExamineeStatus> captor = ArgumentCaptor.forClass(ExamineeStatus.class);
        verify(examineeStatusRepository).save(captor.capture());
        assertThat(captor.getValue().getCode()).isEqualTo("TKR_CMP");
    }

    @Test
    void updateStatus_DEV_CMP_TKR_REG_응시자_TKR_CMP_INSERT_안함() {
        // Given: 기기 = DEV_CON, 응시자 = TKR_REG (TKR_CON 이 아님 → skip 되어야 함)
        ExamineeStatus mockExamineeStatus = mock(ExamineeStatus.class);
        given(deviceRepository.findByIdAndDeletedFalse(DEVICE_ID)).willReturn(Optional.of(mockDevice));
        given(mockDevice.getExaminee()).willReturn(mockExaminee);
        given(mockExaminee.getId()).willReturn(EXAMINEE_ID);
        given(mockExaminee.getExamId()).willReturn(EXAM_ID);
        given(mockDevice.getId()).willReturn(DEVICE_ID);
        given(deviceStatusRepository.findTopByDeviceIdOrderByChangedAtDesc(DEVICE_ID))
                .willReturn(Optional.of(mockDeviceStatus));
        given(mockDeviceStatus.getCode()).willReturn("DEV_CON");
        given(deviceStatusRepository.save(any())).willReturn(mockDeviceStatus);
        given(mockDeviceStatus.getChangedAt()).willReturn(LocalDateTime.now());

        given(examineeStatusRepository.findTopByExamineeIdOrderByChangedAtDesc(EXAMINEE_ID))
                .willReturn(Optional.of(mockExamineeStatus));
        given(mockExamineeStatus.getCode()).willReturn("TKR_REG");

        // When
        deviceService.updateStatus(
                EXAMINEE_ID, DEVICE_ID, new DeviceRequestDto.UpdateStatus("DEV_CMP"));

        // Then: examineeStatus 추가 INSERT 없음
        verify(examineeStatusRepository, never()).save(any(ExamineeStatus.class));
    }

    @Test
    void updateStatus_DEV_CMP_Redis_heartbeat_키_삭제() {
        // Given: 기기 = DEV_CON (응시자 상태 stub 생략 — Mockito 가 Optional.empty 기본 반환)
        given(deviceRepository.findByIdAndDeletedFalse(DEVICE_ID)).willReturn(Optional.of(mockDevice));
        given(mockDevice.getExaminee()).willReturn(mockExaminee);
        given(mockExaminee.getId()).willReturn(EXAMINEE_ID);
        given(mockExaminee.getExamId()).willReturn(EXAM_ID);
        given(mockDevice.getId()).willReturn(DEVICE_ID);
        given(deviceStatusRepository.findTopByDeviceIdOrderByChangedAtDesc(DEVICE_ID))
                .willReturn(Optional.of(mockDeviceStatus));
        given(mockDeviceStatus.getCode()).willReturn("DEV_CON");
        given(deviceStatusRepository.save(any())).willReturn(mockDeviceStatus);
        given(mockDeviceStatus.getChangedAt()).willReturn(LocalDateTime.now());

        // When
        deviceService.updateStatus(
                EXAMINEE_ID, DEVICE_ID, new DeviceRequestDto.UpdateStatus("DEV_CMP"));

        // Then: heartbeat 키 삭제 호출됨
        verify(redisTemplate).delete("heartbeat:" + EXAM_ID + ":" + DEVICE_ID);
    }
}
