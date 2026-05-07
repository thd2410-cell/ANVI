package com.ssafy.anvi.web.domain.precheck.service;

import com.ssafy.anvi.web.domain.device.entity.ExamineeDevice;
import com.ssafy.anvi.web.domain.device.repository.ExamineeDeviceRepository;
import com.ssafy.anvi.web.domain.exam.entity.Exam;
import com.ssafy.anvi.web.domain.examinee.entity.Examinee;
import com.ssafy.anvi.web.domain.examinee.repository.ExamineeRepository;
import com.ssafy.anvi.web.domain.precheck.dto.PrecheckResponseDto;
import com.ssafy.anvi.web.domain.precheck.entity.PrecheckResult;
import com.ssafy.anvi.web.domain.precheck.repository.PrecheckResultRepository;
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
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class PrecheckServiceTest {

    @Mock private PrecheckResultRepository precheckResultRepository;
    @Mock private ExamineeRepository examineeRepository;
    @Mock private ExamineeDeviceRepository examineeDeviceRepository;

    @InjectMocks
    private PrecheckService precheckService;

    private static final Integer PROCTOR_ID = 1;
    private static final Integer OTHER_PROCTOR_ID = 99;
    private static final Integer EXAM_ID = 10;
    private static final Integer EXAMINEE_ID = 100;
    private static final Integer DEVICE_ID = 500;

    // ============================================================ getByExaminee

    @Test
    @DisplayName("getByExaminee: 정상 — 모든 항목 통과")
    void getByExaminee_Success_AllPassed() {
        Examinee examinee = examineeWithProctor(PROCTOR_ID);
        ExamineeDevice device = deviceFor(examinee);
        PrecheckResult precheck = precheckOf(device, true, true, true, true);
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(examinee));
        given(examineeDeviceRepository
                .findFirstByExamineeIdAndDeletedFalseOrderByUpdatedAtDescIdDesc(EXAMINEE_ID))
                .willReturn(Optional.of(device));
        given(precheckResultRepository
                .findFirstByDeviceIdAndDeletedFalseOrderByUpdatedAtDescIdDesc(DEVICE_ID))
                .willReturn(Optional.of(precheck));

        PrecheckResponseDto.Result result = precheckService.getByExaminee(PROCTOR_ID, EXAMINEE_ID);

        assertThat(result.getDeviceId()).isEqualTo(DEVICE_ID);
        assertThat(result.getAllPassed()).isTrue();
        assertThat(result.getIdentityVerified()).isTrue();
    }

    @Test
    @DisplayName("getByExaminee: 일부 실패 — allPassed = false")
    void getByExaminee_PartialFail() {
        Examinee examinee = examineeWithProctor(PROCTOR_ID);
        ExamineeDevice device = deviceFor(examinee);
        PrecheckResult precheck = precheckOf(device, true, false, true, true);  // identity false
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(examinee));
        given(examineeDeviceRepository
                .findFirstByExamineeIdAndDeletedFalseOrderByUpdatedAtDescIdDesc(EXAMINEE_ID))
                .willReturn(Optional.of(device));
        given(precheckResultRepository
                .findFirstByDeviceIdAndDeletedFalseOrderByUpdatedAtDescIdDesc(DEVICE_ID))
                .willReturn(Optional.of(precheck));

        PrecheckResponseDto.Result result = precheckService.getByExaminee(PROCTOR_ID, EXAMINEE_ID);

        assertThat(result.getAllPassed()).isFalse();
        assertThat(result.getIdentityVerified()).isFalse();
    }

    @Test
    @DisplayName("getByExaminee: 응시자 미존재 → EXAMINEE_NOT_FOUND")
    void getByExaminee_ExamineeNotFound() {
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.empty());

        assertThatThrownBy(() -> precheckService.getByExaminee(PROCTOR_ID, EXAMINEE_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAMINEE_NOT_FOUND);
    }

    @Test
    @DisplayName("getByExaminee: 타 감독관 응시자 → EXAMINEE_NOT_FOUND")
    void getByExaminee_OtherProctor_ReturnsNotFound() {
        Examinee examinee = examineeWithProctor(OTHER_PROCTOR_ID);
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(examinee));

        assertThatThrownBy(() -> precheckService.getByExaminee(PROCTOR_ID, EXAMINEE_ID))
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

        assertThatThrownBy(() -> precheckService.getByExaminee(PROCTOR_ID, EXAMINEE_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.DEVICE_NOT_REGISTERED);
    }

    @Test
    @DisplayName("getByExaminee: device 는 있지만 precheck 0건 → PRECHECK_NOT_PERFORMED")
    void getByExaminee_PrecheckNotPerformed() {
        Examinee examinee = examineeWithProctor(PROCTOR_ID);
        ExamineeDevice device = deviceFor(examinee);
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(examinee));
        given(examineeDeviceRepository
                .findFirstByExamineeIdAndDeletedFalseOrderByUpdatedAtDescIdDesc(EXAMINEE_ID))
                .willReturn(Optional.of(device));
        given(precheckResultRepository
                .findFirstByDeviceIdAndDeletedFalseOrderByUpdatedAtDescIdDesc(DEVICE_ID))
                .willReturn(Optional.empty());

        assertThatThrownBy(() -> precheckService.getByExaminee(PROCTOR_ID, EXAMINEE_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.PRECHECK_NOT_PERFORMED);
    }

    // ============================================================ resolvePrecheckOrNull

    @Test
    @DisplayName("resolvePrecheckOrNull: device 없으면 null")
    void resolvePrecheckOrNull_NoDevice_ReturnsNull() {
        given(examineeDeviceRepository
                .findFirstByExamineeIdAndDeletedFalseOrderByUpdatedAtDescIdDesc(EXAMINEE_ID))
                .willReturn(Optional.empty());

        assertThat(precheckService.resolvePrecheckOrNull(EXAMINEE_ID)).isNull();
    }

    @Test
    @DisplayName("resolvePrecheckOrNull: device 있고 precheck 없으면 null")
    void resolvePrecheckOrNull_NoPrecheck_ReturnsNull() {
        Examinee examinee = examineeWithProctor(PROCTOR_ID);
        ExamineeDevice device = deviceFor(examinee);
        given(examineeDeviceRepository
                .findFirstByExamineeIdAndDeletedFalseOrderByUpdatedAtDescIdDesc(EXAMINEE_ID))
                .willReturn(Optional.of(device));
        given(precheckResultRepository
                .findFirstByDeviceIdAndDeletedFalseOrderByUpdatedAtDescIdDesc(DEVICE_ID))
                .willReturn(Optional.empty());

        assertThat(precheckService.resolvePrecheckOrNull(EXAMINEE_ID)).isNull();
    }

    @Test
    @DisplayName("resolvePrecheckOrNull: device 는 있는데 precheck 가 deleted=true 인 경우 null (soft-delete 정책)")
    void resolvePrecheckOrNull_PrecheckSoftDeleted_ReturnsNull() {
        // findFirstBy...DeletedFalse 가 deleted=true row 를 자연스럽게 필터링한다는 가정 검증.
        // mock 자체에서 빈 Optional 반환으로 동일 동작 시뮬레이션.
        Examinee examinee = examineeWithProctor(PROCTOR_ID);
        ExamineeDevice device = deviceFor(examinee);
        given(examineeDeviceRepository
                .findFirstByExamineeIdAndDeletedFalseOrderByUpdatedAtDescIdDesc(EXAMINEE_ID))
                .willReturn(Optional.of(device));
        // precheck row 가 있긴 하지만 deleted=true 라 findFirstBy...DeletedFalse 는 empty 반환
        given(precheckResultRepository
                .findFirstByDeviceIdAndDeletedFalseOrderByUpdatedAtDescIdDesc(DEVICE_ID))
                .willReturn(Optional.empty());

        assertThat(precheckService.resolvePrecheckOrNull(EXAMINEE_ID)).isNull();
    }

    // ============================================================ resolvePrecheckDoneByExamineeIds

    @Test
    @DisplayName("resolvePrecheckDoneByExamineeIds: 빈 IN-list 면 빈 Map (native query 우회)")
    void resolvePrecheckDoneByExamineeIds_EmptyList() {
        Map<Integer, Boolean> result = precheckService.resolvePrecheckDoneByExamineeIds(List.of());

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("resolvePrecheckDoneByExamineeIds: allPassed=true / false / null (precheck 없음) 모두 정규화")
    void resolvePrecheckDoneByExamineeIds_NormalizesNullToFalse() {
        // 응시자 101 → allPassed=true, 102 → false, 103 → null (precheck 없음)
        given(precheckResultRepository.findAllPassedByExamineeIds(anyList()))
                .willReturn(List.<Object[]>of(
                        new Object[]{101, Boolean.TRUE},
                        new Object[]{102, Boolean.FALSE},
                        new Object[]{103, null}
                ));

        Map<Integer, Boolean> result =
                precheckService.resolvePrecheckDoneByExamineeIds(List.of(101, 102, 103));

        assertThat(result).containsEntry(101, true);
        assertThat(result).containsEntry(102, false);
        assertThat(result).containsEntry(103, false);   // null → false 정규화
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

    private static ExamineeDevice deviceFor(Examinee examinee) {
        ExamineeDevice d = ExamineeDevice.builder()
                .examinee(examinee)
                .deviceModel("Galaxy S24")
                .build();
        ReflectionTestUtils.setField(d, "id", DEVICE_ID);
        return d;
    }

    private static PrecheckResult precheckOf(ExamineeDevice device,
                                              boolean batteryOff, boolean identity,
                                              boolean environment, boolean camera) {
        PrecheckResult p = PrecheckResult.builder()
                .device(device)
                .batteryOptimizationOff(batteryOff)
                .identityVerified(identity)
                .environmentVerified(environment)
                .cameraPositionVerified(camera)
                .build();
        ReflectionTestUtils.setField(p, "id", 1);
        return p;
    }
}
