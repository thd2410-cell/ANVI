package com.ssafy.anvi.web.domain.device.service;

import com.ssafy.anvi.web.domain.device.dto.DeviceResponseDto;
import com.ssafy.anvi.web.domain.device.entity.ExamineeDevice;
import com.ssafy.anvi.web.domain.device.entity.ExamineeDeviceStatus;
import com.ssafy.anvi.web.domain.device.repository.ExamineeDeviceRepository;
import com.ssafy.anvi.web.domain.device.repository.ExamineeDeviceStatusRepository;
import com.ssafy.anvi.web.domain.device.type.DeviceStatusCode;
import com.ssafy.anvi.web.domain.examinee.entity.Examinee;
import com.ssafy.anvi.web.domain.examinee.repository.ExamineeRepository;
import com.ssafy.anvi.web.global.exception.BusinessException;
import com.ssafy.anvi.web.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * 응시자 기기 도메인 서비스.
 * App Server가 INSERT/UPDATE 책임. Web Server는 조회만 수행 (책임 분리).
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DeviceService {

    private final ExamineeDeviceRepository examineeDeviceRepository;
    private final ExamineeDeviceStatusRepository examineeDeviceStatusRepository;
    private final ExamineeRepository examineeRepository;

    /**
     * 응시자 현재 기기 정보 조회.
     * 응시자의 가장 최근 device 1건과 그 기기의 최신 상태를 함께 반환한다.
     * 권한 검증: 응시자가 본 감독관 소유인지 확인. 미존재/타 감독관은 모두 EXAMINEE_NOT_FOUND.
     * 응시자에게 device가 없으면 DEVICE_NOT_REGISTERED.
     */
    public DeviceResponseDto.Info getByExaminee(Integer proctorId, Integer examineeId) {
        Examinee examinee = loadExamineeOwned(proctorId, examineeId);
        ExamineeDevice device = examineeDeviceRepository
                .findFirstByExamineeIdAndDeletedFalseOrderByUpdatedAtDescIdDesc(examinee.getId())
                .orElseThrow(() -> new BusinessException(ErrorCode.DEVICE_NOT_REGISTERED));
        String currentStatus = currentStatusValue(device.getId());
        return DeviceResponseDto.Info.from(device, currentStatus);
    }

    /**
     * 기기 상태 이력 조회.
     * 권한 검증: device → examinee → exam → proctor 4단계 체인.
     * 미존재/타 감독관 모두 DEVICE_NOT_FOUND (resource ID enumeration 방지).
     */
    public DeviceResponseDto.StatusHistory statusHistory(Integer proctorId, Integer deviceId) {
        ExamineeDevice device = loadDeviceOwned(proctorId, deviceId);
        List<DeviceResponseDto.StatusHistoryItem> items = examineeDeviceStatusRepository
                .findByDeviceIdOrderByChangedAtDescIdDesc(device.getId()).stream()
                .map(DeviceResponseDto.StatusHistoryItem::from)
                .toList();
        return DeviceResponseDto.StatusHistory.of(items);
    }

    // ============================================================ read model helpers
    // ExamineeService/ExamService가 호출. 권한 검증은 호출자가 이미 수행한 응시자 ID 가정.

    /**
     * 응시자의 현재 device 정보 조회.
     * device가 없으면 null 반환.
     */
    public DeviceResponseDto.Info resolveDeviceInfoOrNull(Integer examineeId) {
        return examineeDeviceRepository
                .findFirstByExamineeIdAndDeletedFalseOrderByUpdatedAtDescIdDesc(examineeId)
                .map(d -> DeviceResponseDto.Info.from(d, currentStatusValue(d.getId())))
                .orElse(null);
    }

    /**
     * 응시자의 deviceConnectionStatus 응답값 조회.
     * device가 없으면 null 반환.
     */
    public String resolveDeviceConnectionStatus(Integer examineeId) {
        return examineeDeviceRepository
                .findFirstByExamineeIdAndDeletedFalseOrderByUpdatedAtDescIdDesc(examineeId)
                .map(d -> currentStatusValue(d.getId()))
                .orElse(null);
    }

    /**
     * 시험의 DEV_DIS 응시자 수.
     * - latest_status 집계 결과를 순회하며 DISCONNECTED만 추출
     * - 알 수 없는 코드는 무시 + log.warn
     */
    public long countDisconnectedByExamId(Integer examId) {
        for (Object[] row : examineeDeviceStatusRepository.countLatestStatusByExamId(examId)) {
            String code = (String) row[0];
            long count = ((Number) row[1]).longValue();
            Optional<DeviceStatusCode> matched = DeviceStatusCode.tryFromDbCode(code);
            if (matched.isEmpty()) {
                log.warn("[device_status] unknown code in latest_status aggregate. examId={} code={} count={}",
                        examId, code, count);
                continue;
            }
            if (matched.get() == DeviceStatusCode.DISCONNECTED) return count;
        }
        return 0L;
    }

    // ==================================================================== helpers

    /**
     * 응시자 조회 + 소유권 검증.
     * 미존재 또는 타 감독관 소유면 모두 EXAMINEE_NOT_FOUND를 던진다 (resource ID enumeration 방지).
     */
    private Examinee loadExamineeOwned(Integer proctorId, Integer examineeId) {
        Examinee examinee = examineeRepository.findByIdAndDeletedFalse(examineeId)
                .orElseThrow(() -> new BusinessException(ErrorCode.EXAMINEE_NOT_FOUND));
        if (!Objects.equals(examinee.getExam().getProctor().getId(), proctorId)) {
            throw new BusinessException(ErrorCode.EXAMINEE_NOT_FOUND);
        }
        return examinee;
    }

    /**
     * 기기 조회 + 소유권 검증 (device → examinee → exam → proctor 4단계 체인).
     * 미존재 또는 타 감독관 소유면 모두 DEVICE_NOT_FOUND를 던진다.
     * entity 객체 그래프 navigation 으로 처리 — 별도 examRepository 호출 없이 LAZY proxy 활용.
     */
    private ExamineeDevice loadDeviceOwned(Integer proctorId, Integer deviceId) {
        ExamineeDevice device = examineeDeviceRepository.findByIdAndDeletedFalse(deviceId)
                .orElseThrow(() -> new BusinessException(ErrorCode.DEVICE_NOT_FOUND));
        Integer ownerProctorId = device.getExaminee().getExam().getProctor().getId();
        if (!Objects.equals(ownerProctorId, proctorId)) {
            throw new BusinessException(ErrorCode.DEVICE_NOT_FOUND);
        }
        return device;
    }

    /**
     * 기기의 최신 상태 → response value 변환.
     * - 이력 0건이면 null 반환 + log.warn (비정상 상태 — 정상 CONNECTED로 위장 X)
     * - 매칭 실패 코드는 trim 한 raw 값 그대로 반환 + log.warn
     */
    private String currentStatusValue(Integer deviceId) {
        Optional<ExamineeDeviceStatus> latest =
                examineeDeviceStatusRepository.findTopByDeviceIdOrderByChangedAtDescIdDesc(deviceId);
        if (latest.isEmpty()) {
            log.warn("[device_status] no status history for deviceId={}", deviceId);
            return null;
        }
        String rawCode = latest.get().getCode();
        Optional<DeviceStatusCode> matched = DeviceStatusCode.tryFromDbCode(rawCode);
        if (matched.isEmpty()) {
            log.warn("[device_status] unknown code: {}", rawCode);
            return rawCode == null ? null : rawCode.trim();
        }
        return matched.get().getResponseValue();
    }
}
