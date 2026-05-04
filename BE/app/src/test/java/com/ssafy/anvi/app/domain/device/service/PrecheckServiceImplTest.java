package com.ssafy.anvi.app.domain.device.service;

import com.ssafy.anvi.app.domain.device.dto.PrecheckRequestDto;
import com.ssafy.anvi.app.domain.device.dto.PrecheckResponseDto;
import com.ssafy.anvi.app.domain.device.entity.ExamineeDevice;
import com.ssafy.anvi.app.domain.device.entity.PrecheckResult;
import com.ssafy.anvi.app.domain.device.repository.ExamineeDeviceRepository;
import com.ssafy.anvi.app.domain.device.repository.PrecheckResultRepository;
import com.ssafy.anvi.app.domain.exam.entity.Examinee;
import com.ssafy.anvi.app.domain.exam.repository.ExamineeRepository;
import com.ssafy.anvi.app.global.exception.BusinessException;
import com.ssafy.anvi.app.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class PrecheckServiceImplTest {

    @Mock ExamineeRepository examineeRepository;
    @Mock ExamineeDeviceRepository deviceRepository;
    @Mock PrecheckResultRepository precheckResultRepository;

    @InjectMocks PrecheckServiceImpl precheckService;

    private static final Integer EXAMINEE_ID = 1;
    private static final Integer DEVICE_ID = 42;

    private Examinee mockExaminee;
    private ExamineeDevice mockDevice;
    private PrecheckResult mockPrecheck;

    @BeforeEach
    void setUp() {
        mockExaminee = mock(Examinee.class);
        mockDevice = mock(ExamineeDevice.class);
        mockPrecheck = mock(PrecheckResult.class);
    }

    // 공통: 기기 소유권 검증 + 최신 precheck 조회 stub
    private void stubValidDeviceAndPrecheck() {
        given(deviceRepository.findByIdAndDeletedFalse(DEVICE_ID)).willReturn(Optional.of(mockDevice));
        given(mockDevice.getExaminee()).willReturn(mockExaminee);
        given(mockExaminee.getId()).willReturn(EXAMINEE_ID);
        given(mockDevice.getId()).willReturn(DEVICE_ID);
        given(precheckResultRepository.findTopByDevice_IdAndDeletedFalseOrderByCreatedAtDesc(DEVICE_ID))
                .willReturn(Optional.of(mockPrecheck));
    }

    // 공통: StepResult DTO 변환을 위한 mockPrecheck 필드 stub
    private void stubPrecheckForStepResult() {
        given(mockPrecheck.getId()).willReturn(17);
        given(mockPrecheck.getDevice()).willReturn(mockDevice);
        given(mockPrecheck.getUpdatedAt()).willReturn(LocalDateTime.now());
    }

    // ====== saveBattery ======

    @Test
    void saveBattery_성공() {
        stubValidDeviceAndPrecheck();
        stubPrecheckForStepResult();
        given(precheckResultRepository.save(mockPrecheck)).willReturn(mockPrecheck);
        given(mockPrecheck.getBatteryOptimizationOff()).willReturn(true);

        PrecheckResponseDto.StepResult result = precheckService.saveBattery(
                EXAMINEE_ID, DEVICE_ID,
                new PrecheckRequestDto.Battery(true, null));

        verify(mockPrecheck).updateBattery(true, null);
        assertThat(result.precheckId()).isEqualTo(17);
        assertThat(result.batteryOptimizationOff()).isTrue();
    }

    @Test
    void saveBattery_기기_없음_DEVICE_NOT_FOUND() {
        given(deviceRepository.findByIdAndDeletedFalse(DEVICE_ID)).willReturn(Optional.empty());

        assertThatThrownBy(() -> precheckService.saveBattery(
                EXAMINEE_ID, DEVICE_ID,
                new PrecheckRequestDto.Battery(true, null)))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.DEVICE_NOT_FOUND));
    }

    @Test
    void saveBattery_사전점검_없음_PRECHECK_NOT_FOUND() {
        given(deviceRepository.findByIdAndDeletedFalse(DEVICE_ID)).willReturn(Optional.of(mockDevice));
        given(mockDevice.getExaminee()).willReturn(mockExaminee);
        given(mockExaminee.getId()).willReturn(EXAMINEE_ID);
        given(mockDevice.getId()).willReturn(DEVICE_ID);
        given(precheckResultRepository.findTopByDevice_IdAndDeletedFalseOrderByCreatedAtDesc(DEVICE_ID))
                .willReturn(Optional.empty());

        assertThatThrownBy(() -> precheckService.saveBattery(
                EXAMINEE_ID, DEVICE_ID,
                new PrecheckRequestDto.Battery(true, null)))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.PRECHECK_NOT_FOUND));
    }

    // ====== saveIdentity ======

    @Test
    void saveIdentity_이름_일치_identityVerified_true() {
        stubValidDeviceAndPrecheck();
        stubPrecheckForStepResult();
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(mockExaminee));
        given(mockExaminee.getName()).willReturn("홍길동");
        given(precheckResultRepository.save(mockPrecheck)).willReturn(mockPrecheck);
        given(mockPrecheck.getIdentityVerified()).willReturn(true);

        PrecheckResponseDto.StepResult result = precheckService.saveIdentity(
                EXAMINEE_ID, DEVICE_ID,
                new PrecheckRequestDto.Identity("홍길동"));

        verify(mockPrecheck).updateIdentity(true);
        assertThat(result.identityVerified()).isTrue();
    }

    @Test
    void saveIdentity_이름_불일치_identityVerified_false() {
        stubValidDeviceAndPrecheck();
        stubPrecheckForStepResult();
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(mockExaminee));
        given(mockExaminee.getName()).willReturn("홍길동");
        given(precheckResultRepository.save(mockPrecheck)).willReturn(mockPrecheck);
        given(mockPrecheck.getIdentityVerified()).willReturn(false);

        PrecheckResponseDto.StepResult result = precheckService.saveIdentity(
                EXAMINEE_ID, DEVICE_ID,
                new PrecheckRequestDto.Identity("김철수"));

        verify(mockPrecheck).updateIdentity(false);
        assertThat(result.identityVerified()).isFalse();
    }

    // ====== saveEnvironment ======

    @Test
    void saveEnvironment_성공() {
        stubValidDeviceAndPrecheck();
        stubPrecheckForStepResult();
        given(precheckResultRepository.save(mockPrecheck)).willReturn(mockPrecheck);
        given(mockPrecheck.getEnvironmentVerified()).willReturn(true);

        PrecheckResponseDto.StepResult result = precheckService.saveEnvironment(
                EXAMINEE_ID, DEVICE_ID,
                new PrecheckRequestDto.Environment(true));

        verify(mockPrecheck).updateEnvironment(true);
        assertThat(result.environmentVerified()).isTrue();
    }

    // ====== saveCamera ======

    @Test
    void saveCamera_성공() {
        stubValidDeviceAndPrecheck();
        stubPrecheckForStepResult();
        given(precheckResultRepository.save(mockPrecheck)).willReturn(mockPrecheck);
        given(mockPrecheck.getCameraPositionVerified()).willReturn(true);

        PrecheckResponseDto.StepResult result = precheckService.saveCamera(
                EXAMINEE_ID, DEVICE_ID,
                new PrecheckRequestDto.Camera(true));

        verify(mockPrecheck).updateCamera(true);
        assertThat(result.cameraPositionVerified()).isTrue();
    }

    // ====== get ======

    @Test
    void get_성공() {
        given(deviceRepository.findByIdAndDeletedFalse(DEVICE_ID)).willReturn(Optional.of(mockDevice));
        given(mockDevice.getExaminee()).willReturn(mockExaminee);
        given(mockExaminee.getId()).willReturn(EXAMINEE_ID);
        given(mockDevice.getId()).willReturn(DEVICE_ID);
        given(precheckResultRepository.findTopByDevice_IdAndDeletedFalseOrderByCreatedAtDesc(DEVICE_ID))
                .willReturn(Optional.of(mockPrecheck));
        given(mockPrecheck.getId()).willReturn(17);
        given(mockPrecheck.getDevice()).willReturn(mockDevice);

        PrecheckResponseDto.Detail result = precheckService.get(EXAMINEE_ID, DEVICE_ID);

        assertThat(result.precheckId()).isEqualTo(17);
        assertThat(result.deviceId()).isEqualTo(DEVICE_ID);
    }

    @Test
    void get_사전점검_없음_PRECHECK_NOT_FOUND() {
        given(deviceRepository.findByIdAndDeletedFalse(DEVICE_ID)).willReturn(Optional.of(mockDevice));
        given(mockDevice.getExaminee()).willReturn(mockExaminee);
        given(mockExaminee.getId()).willReturn(EXAMINEE_ID);
        given(mockDevice.getId()).willReturn(DEVICE_ID);
        given(precheckResultRepository.findTopByDevice_IdAndDeletedFalseOrderByCreatedAtDesc(DEVICE_ID))
                .willReturn(Optional.empty());

        assertThatThrownBy(() -> precheckService.get(EXAMINEE_ID, DEVICE_ID))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.PRECHECK_NOT_FOUND));
    }
}
