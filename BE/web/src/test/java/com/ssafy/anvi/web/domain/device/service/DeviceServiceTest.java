package com.ssafy.anvi.web.domain.device.service;

import com.ssafy.anvi.web.domain.device.dto.DeviceResponseDto;
import com.ssafy.anvi.web.domain.device.entity.ExamineeDevice;
import com.ssafy.anvi.web.domain.device.entity.ExamineeDeviceStatus;
import com.ssafy.anvi.web.domain.device.repository.ExamineeDeviceRepository;
import com.ssafy.anvi.web.domain.device.repository.ExamineeDeviceStatusRepository;
import com.ssafy.anvi.web.domain.device.type.AiDelegate;
import com.ssafy.anvi.web.domain.device.type.DeviceStatusCode;
import com.ssafy.anvi.web.domain.exam.entity.Exam;
import com.ssafy.anvi.web.domain.examinee.entity.Examinee;
import com.ssafy.anvi.web.domain.examinee.repository.ExamineeRepository;
import com.ssafy.anvi.web.domain.proctor.entity.Proctor;
import com.ssafy.anvi.web.global.exception.BusinessException;
import com.ssafy.anvi.web.global.exception.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class DeviceServiceTest {

    @Mock private ExamineeDeviceRepository examineeDeviceRepository;
    @Mock private ExamineeDeviceStatusRepository examineeDeviceStatusRepository;
    @Mock private ExamineeRepository examineeRepository;

    @InjectMocks
    private DeviceService deviceService;

    private static final Integer PROCTOR_ID = 1;
    private static final Integer OTHER_PROCTOR_ID = 99;
    private static final Integer EXAM_ID = 10;
    private static final Integer EXAMINEE_ID = 100;
    private static final Integer DEVICE_ID = 500;

    // ============================================================ getByExaminee

    @Test
    @DisplayName("getByExaminee: 정상 — device + currentStatus 모두 채워진 응답")
    void getByExaminee_Success() {
        Examinee examinee = examineeWithProctor(PROCTOR_ID);
        ExamineeDevice device = deviceFor(examinee, AiDelegate.NPU);
        ExamineeDeviceStatus latest = statusOf(device, DeviceStatusCode.CONNECTED.getDbCode());
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(examinee));
        given(examineeDeviceRepository
                .findFirstByExamineeIdAndDeletedFalseOrderByUpdatedAtDescIdDesc(EXAMINEE_ID))
                .willReturn(Optional.of(device));
        given(examineeDeviceStatusRepository
                .findTopByDeviceIdOrderByChangedAtDescIdDesc(DEVICE_ID))
                .willReturn(Optional.of(latest));

        DeviceResponseDto.Info result = deviceService.getByExaminee(PROCTOR_ID, EXAMINEE_ID);

        assertThat(result.getDeviceId()).isEqualTo(DEVICE_ID);
        assertThat(result.getDeviceModel()).isEqualTo("Galaxy S24");
        assertThat(result.getAiDelegate()).isEqualTo(AiDelegate.NPU);
        assertThat(result.getCurrentStatus()).isEqualTo("CONNECTED");
    }

    @Test
    @DisplayName("getByExaminee: 응시자 미존재 → EXAMINEE_NOT_FOUND")
    void getByExaminee_ExamineeNotFound() {
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.empty());

        assertThatThrownBy(() -> deviceService.getByExaminee(PROCTOR_ID, EXAMINEE_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAMINEE_NOT_FOUND);
    }

    @Test
    @DisplayName("getByExaminee: 타 감독관 응시자 → EXAMINEE_NOT_FOUND (resource ID enumeration 방지)")
    void getByExaminee_OtherProctor_ReturnsNotFound() {
        Examinee examinee = examineeWithProctor(OTHER_PROCTOR_ID);
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(examinee));

        assertThatThrownBy(() -> deviceService.getByExaminee(PROCTOR_ID, EXAMINEE_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAMINEE_NOT_FOUND);
    }

    @Test
    @DisplayName("getByExaminee: device 0건 → DEVICE_NOT_REGISTERED")
    void getByExaminee_DeviceNotRegistered() {
        Examinee examinee = examineeWithProctor(PROCTOR_ID);
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(examinee));
        given(examineeDeviceRepository
                .findFirstByExamineeIdAndDeletedFalseOrderByUpdatedAtDescIdDesc(EXAMINEE_ID))
                .willReturn(Optional.empty());

        assertThatThrownBy(() -> deviceService.getByExaminee(PROCTOR_ID, EXAMINEE_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.DEVICE_NOT_REGISTERED);
    }

    @Test
    @DisplayName("getByExaminee: 이력 0건 → currentStatus = null (CONNECTED 디폴트 X)")
    void getByExaminee_NoStatusHistory_NullCurrentStatus() {
        Examinee examinee = examineeWithProctor(PROCTOR_ID);
        ExamineeDevice device = deviceFor(examinee, AiDelegate.NPU);
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(examinee));
        given(examineeDeviceRepository
                .findFirstByExamineeIdAndDeletedFalseOrderByUpdatedAtDescIdDesc(EXAMINEE_ID))
                .willReturn(Optional.of(device));
        given(examineeDeviceStatusRepository
                .findTopByDeviceIdOrderByChangedAtDescIdDesc(DEVICE_ID))
                .willReturn(Optional.empty());

        DeviceResponseDto.Info result = deviceService.getByExaminee(PROCTOR_ID, EXAMINEE_ID);

        assertThat(result.getCurrentStatus()).isNull();
    }

    // ============================================================ statusHistory

    @Test
    @DisplayName("statusHistory: 정상 — 최신순 응답, code trim 처리")
    void statusHistory_Success() {
        Examinee examinee = examineeWithProctor(PROCTOR_ID);
        ExamineeDevice device = deviceFor(examinee, AiDelegate.NPU);
        given(examineeDeviceRepository.findByIdAndDeletedFalse(DEVICE_ID))
                .willReturn(Optional.of(device));

        // CHAR(7) padding 시뮬레이션 — "DEV_DIS " 같이 trailing space 가능
        ExamineeDeviceStatus s1 = statusOf(device, "DEV_DIS ");
        ExamineeDeviceStatus s2 = statusOf(device, "DEV_CON");
        ReflectionTestUtils.setField(s1, "id", 2);
        ReflectionTestUtils.setField(s2, "id", 1);
        given(examineeDeviceStatusRepository.findByDeviceIdOrderByChangedAtDescIdDesc(DEVICE_ID))
                .willReturn(List.of(s1, s2));

        DeviceResponseDto.StatusHistory result = deviceService.statusHistory(PROCTOR_ID, DEVICE_ID);

        assertThat(result.getStatusHistory()).hasSize(2);
        // trim 처리되어 raw 노출
        assertThat(result.getStatusHistory().get(0).getCode()).isEqualTo("DEV_DIS");
        assertThat(result.getStatusHistory().get(1).getCode()).isEqualTo("DEV_CON");
    }

    @Test
    @DisplayName("statusHistory: device 미존재 → DEVICE_NOT_FOUND")
    void statusHistory_DeviceNotFound() {
        given(examineeDeviceRepository.findByIdAndDeletedFalse(DEVICE_ID)).willReturn(Optional.empty());

        assertThatThrownBy(() -> deviceService.statusHistory(PROCTOR_ID, DEVICE_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.DEVICE_NOT_FOUND);
    }

    @Test
    @DisplayName("statusHistory: 타 감독관 device → DEVICE_NOT_FOUND")
    void statusHistory_OtherProctor_ReturnsNotFound() {
        Examinee examinee = examineeWithProctor(OTHER_PROCTOR_ID);
        ExamineeDevice device = deviceFor(examinee, AiDelegate.NPU);
        given(examineeDeviceRepository.findByIdAndDeletedFalse(DEVICE_ID))
                .willReturn(Optional.of(device));

        assertThatThrownBy(() -> deviceService.statusHistory(PROCTOR_ID, DEVICE_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.DEVICE_NOT_FOUND);
    }

    // ============================================================ resolveDeviceConnectionStatus

    @Test
    @DisplayName("resolveDeviceConnectionStatus: device 없으면 null")
    void resolveDeviceConnectionStatus_NoDevice_ReturnsNull() {
        given(examineeDeviceRepository
                .findFirstByExamineeIdAndDeletedFalseOrderByUpdatedAtDescIdDesc(EXAMINEE_ID))
                .willReturn(Optional.empty());

        assertThat(deviceService.resolveDeviceConnectionStatus(EXAMINEE_ID)).isNull();
    }

    @Test
    @DisplayName("resolveDeviceConnectionStatus: device 있고 이력 0건이어도 null")
    void resolveDeviceConnectionStatus_DeviceButNoStatus_ReturnsNull() {
        Examinee examinee = examineeWithProctor(PROCTOR_ID);
        ExamineeDevice device = deviceFor(examinee, AiDelegate.NPU);
        given(examineeDeviceRepository
                .findFirstByExamineeIdAndDeletedFalseOrderByUpdatedAtDescIdDesc(EXAMINEE_ID))
                .willReturn(Optional.of(device));
        given(examineeDeviceStatusRepository
                .findTopByDeviceIdOrderByChangedAtDescIdDesc(DEVICE_ID))
                .willReturn(Optional.empty());

        assertThat(deviceService.resolveDeviceConnectionStatus(EXAMINEE_ID)).isNull();
    }

    // ============================================================ countDisconnectedByExamId

    @Test
    @DisplayName("countDisconnectedByExamId: DEV_DIS 카운트 정확히 추출 + 다른 코드 무시")
    void countDisconnectedByExamId_ExtractsDisconnected() {
        given(examineeDeviceStatusRepository.countLatestStatusByExamId(EXAM_ID))
                .willReturn(List.<Object[]>of(
                        new Object[]{"DEV_CON", 45L},
                        new Object[]{"DEV_DIS", 2L},
                        new Object[]{"DEV_PAU", 1L}
                ));

        assertThat(deviceService.countDisconnectedByExamId(EXAM_ID)).isEqualTo(2L);
    }

    @Test
    @DisplayName("countDisconnectedByExamId: 결과 0 row → 0L")
    void countDisconnectedByExamId_EmptyAggregate_ReturnsZero() {
        given(examineeDeviceStatusRepository.countLatestStatusByExamId(EXAM_ID))
                .willReturn(List.of());

        assertThat(deviceService.countDisconnectedByExamId(EXAM_ID)).isEqualTo(0L);
    }

    @Test
    @DisplayName("countDisconnectedByExamId: unknown code 는 무시 + DEV_DIS 만 반환")
    void countDisconnectedByExamId_UnknownCode_Ignored() {
        given(examineeDeviceStatusRepository.countLatestStatusByExamId(EXAM_ID))
                .willReturn(List.<Object[]>of(
                        new Object[]{"DEV_???", 99L},   // unknown
                        new Object[]{"DEV_DIS", 3L}
                ));

        assertThat(deviceService.countDisconnectedByExamId(EXAM_ID)).isEqualTo(3L);
    }

    // ==================================================================== fixtures

    private static Proctor proctorWithId(Integer id) {
        Proctor p = Proctor.builder()
                .email("p@s.com")
                .password("$2a$10$xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx")
                .name("감독")
                .build();
        ReflectionTestUtils.setField(p, "id", id);
        return p;
    }

    private static Exam examWithProctor(Integer proctorId) {
        Exam exam = Exam.builder()
                .proctor(proctorWithId(proctorId))
                .title("중간고사")
                .scheduledStart(LocalDateTime.of(2026, 5, 1, 9, 0))
                .scheduledEnd(LocalDateTime.of(2026, 5, 1, 11, 0))
                .maxExaminees((short) 100)
                .build();
        ReflectionTestUtils.setField(exam, "id", EXAM_ID);
        return exam;
    }

    private static Examinee examineeWithProctor(Integer proctorId) {
        Examinee e = Examinee.builder()
                .exam(examWithProctor(proctorId))
                .name("홍").email("h@s.com").pinCode("111111").build();
        ReflectionTestUtils.setField(e, "id", EXAMINEE_ID);
        return e;
    }

    private static ExamineeDevice deviceFor(Examinee examinee, AiDelegate delegate) {
        ExamineeDevice d = ExamineeDevice.builder()
                .examinee(examinee)
                .deviceModel("Galaxy S24")
                .osVersion("Android 14")
                .appVersion("1.2.3")
                .deviceInfo("{\"battery\":85}")
                .aiDelegate(delegate)
                .lastHeartbeat(LocalDateTime.of(2026, 5, 1, 10, 0))
                .build();
        ReflectionTestUtils.setField(d, "id", DEVICE_ID);
        ReflectionTestUtils.setField(d, "createdAt", LocalDateTime.of(2026, 5, 1, 9, 0));
        return d;
    }

    private static ExamineeDeviceStatus statusOf(ExamineeDevice device, String code) {
        ExamineeDeviceStatus s = ExamineeDeviceStatus.builder()
                .device(device)
                .changedAt(LocalDateTime.now())
                .code(code)
                .build();
        ReflectionTestUtils.setField(s, "id", 1);
        return s;
    }
}
