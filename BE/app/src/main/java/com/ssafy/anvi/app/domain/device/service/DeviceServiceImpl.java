package com.ssafy.anvi.app.domain.device.service;

import com.ssafy.anvi.app.domain.device.dto.DeviceRequestDto;
import com.ssafy.anvi.app.domain.device.dto.DeviceResponseDto;
import com.ssafy.anvi.app.domain.device.entity.ExamineeDevice;
import com.ssafy.anvi.app.domain.device.entity.ExamineeDeviceStatus;
import com.ssafy.anvi.app.domain.device.entity.PrecheckResult;
import com.ssafy.anvi.app.domain.device.repository.ExamineeDeviceRepository;
import com.ssafy.anvi.app.domain.device.repository.ExamineeDeviceStatusRepository;
import com.ssafy.anvi.app.domain.device.type.DeviceStatusCode;
import com.ssafy.anvi.app.domain.exam.entity.Examinee;
import com.ssafy.anvi.app.domain.exam.entity.ExamineeStatus;
import com.ssafy.anvi.app.domain.exam.repository.ExamineeRepository;
import com.ssafy.anvi.app.domain.exam.repository.ExamineeStatusRepository;
import com.ssafy.anvi.app.domain.exam.type.ExamineeStatusCode;
import com.ssafy.anvi.app.global.exception.BusinessException;
import com.ssafy.anvi.app.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DeviceServiceImpl implements DeviceService {
    private final ExamineeRepository examineeRepository;
    private final ExamineeStatusRepository examineeStatusRepository;
    private final ExamineeDeviceRepository deviceRepository;
    private final ExamineeDeviceStatusRepository deviceStatusRepository;

    private final PrecheckService precheckService;
    private final RedisTemplate<String, Object> redisTemplate;

    private static final String CHANNEL_CONNECTED = "EXAMINEE_CONNECTED";

    private static final String CHANNEL_PAUSED = "EXAMINEE_PAUSED";
    private static final String CHANNEL_DISCONNECTED = "EXAMINEE_DISCONNECTED";

    @Override
    @Transactional
    public DeviceResponseDto.Register register(Integer examineeId, Integer examId, DeviceRequestDto.Register request) {
        Examinee examinee = examineeRepository.findByIdAndDeletedFalse(examineeId)
                .orElseThrow(() -> new BusinessException(ErrorCode.EXAMINEE_NOT_FOUND));

        ExamineeDevice device = deviceRepository.findTopByExaminee_IdAndDeletedFalseOrderByCreatedAtDesc(examineeId)
                .map(existing -> {
                    existing.updateInfo(request.deviceModel(), request.osVersion(), request.appVersion(), request.deviceInfo());
                    return existing;
                })
                .orElseGet(() -> deviceRepository.save(
                        ExamineeDevice.create(examinee, request.deviceModel(), request.osVersion(), request.appVersion(), request.deviceInfo())
                ));

        deviceStatusRepository.save(ExamineeDeviceStatus.of(device.getId(), DeviceStatusCode.CONNECTED.dbCode()));

        PrecheckResult precheck = precheckService.createInitial(device);

        examineeStatusRepository.findTopByExamineeIdOrderByChangedAtDesc(examineeId)
                .filter(s -> ExamineeStatusCode.REGISTERED.dbCode().equals(s.getCode()))
                .ifPresent(s -> examineeStatusRepository.save(ExamineeStatus.of(examineeId, ExamineeStatusCode.CONNECTED.dbCode())));

        redisTemplate.convertAndSend(CHANNEL_CONNECTED, Map.of(
                "type", "EXAMINEE_CONNECTED",
                "examId", examId,
                "examineeId", examineeId,
                "deviceId", device.getId()
        ));

        return new DeviceResponseDto.Register(device.getId(), precheck.getId(), precheck.getCreatedAt());
    }

    @Override
    @Transactional
    public DeviceResponseDto.AiDelegate updateAiDelegate(Integer examineeId, Integer deviceId, DeviceRequestDto.UpdateAiDelegate request) {
        ExamineeDevice device = findDeviceAndValidateOwner(examineeId, deviceId);

        // dirty checking
        device.updateAiDelegate(request.aiDelegate());

        return DeviceResponseDto.AiDelegate.from(device);
    }

    @Override
    @Transactional
    public DeviceResponseDto.StatusChanged updateStatus(Integer examineeId, Integer deviceId, DeviceRequestDto.UpdateStatus request) {
        ExamineeDevice device = findDeviceAndValidateOwner(examineeId, deviceId);

        DeviceStatusCode target = DeviceStatusCode.fromDbCode(request.code());

        ExamineeDeviceStatus currentStatus = deviceStatusRepository.findTopByDeviceIdOrderByChangedAtDesc(deviceId)
                .orElseThrow(() -> new BusinessException(ErrorCode.DEVICE_NOT_FOUND));
        DeviceStatusCode currentCode = DeviceStatusCode.fromDbCode(currentStatus.getCode());

        // 상태 전이 유효성 검사
        // 예시) DEV_CMP(완료) => DEV_CON(접속) 등 허용되지 않는 상태 전이를 막음
        if(!currentCode.canTransitionTo(target))
            throw new BusinessException(ErrorCode.DEVICE_INVALID_STATUS_TRANSITION);

        ExamineeDeviceStatus saved = deviceStatusRepository.save(ExamineeDeviceStatus.of(deviceId, target.dbCode()));


        // 상태별 Redis 이벤트 발행
        // DEV_PAU: 백그라운드 전환 -> 부정행위 가능성. 감독관 즉시 알림 필요
        // DEV_DIS, DEV_CMP: 연결 끊김 또는 완료
        Integer examIdOfDevice = device.getExaminee().getExamId();
        Integer examineeIdOfDevice = device.getExaminee().getId();
        if(target == DeviceStatusCode.PAUSED) {
            redisTemplate.convertAndSend(CHANNEL_PAUSED, Map.of(
                    "type", "EXAMINEE_PAUSED",
                    "examId", examIdOfDevice,
                    "examineeId", examineeIdOfDevice,
                    "deviceId", device.getId()
            ));
        } else if(target == DeviceStatusCode.DISCONNECTED || target == DeviceStatusCode.COMPLETED) {
            redisTemplate.convertAndSend(CHANNEL_DISCONNECTED, Map.of(
                    "type", "EXAMINEE_DISCONNECTED",
                    "examId", examIdOfDevice,
                    "examineeId", examineeIdOfDevice,
                    "deviceId", device.getId()
            ));

            // DEV_CMP 인 경우 (사용자가 명시적으로 시험 종료를 했을 경우) 추가 처리
            // - Redis Heartbeat 키 명시 삭제
            // - 응시자 상태 TKR_CON -> TKR_CMP 전이
            if(target == DeviceStatusCode.COMPLETED) {
                redisTemplate.delete("heartbeat:" + examIdOfDevice + ":" + deviceId);

                examineeStatusRepository.findTopByExamineeIdOrderByChangedAtDesc(examineeIdOfDevice)
                        .filter(s -> ExamineeStatusCode.CONNECTED.dbCode().equals(s.getCode()))
                        .ifPresent(s -> examineeStatusRepository.save(
                                ExamineeStatus.of(examineeIdOfDevice, ExamineeStatusCode.COMPLETED.dbCode())
                        ));
            }
        }

        return DeviceResponseDto.StatusChanged.of(
                deviceId,
                currentCode.dbCode(),
                target.dbCode(),
                saved.getChangedAt()
        );
    }


    // === private helper method ===
    private ExamineeDevice findDeviceAndValidateOwner(Integer examineeId, Integer deviceId) {
        ExamineeDevice device = deviceRepository.findByIdAndDeletedFalse(deviceId)
                .orElseThrow(() -> new BusinessException(ErrorCode.DEVICE_NOT_FOUND));

        if(!device.getExaminee().getId().equals(examineeId))
            throw new BusinessException(ErrorCode.AUTH_FORBIDDEN);

        return device;
    }
}
