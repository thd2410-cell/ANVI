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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PrecheckServiceImpl implements PrecheckService {
    private final ExamineeRepository examineeRepository;
    private final ExamineeDeviceRepository deviceRepository;
    private final PrecheckResultRepository precheckResultRepository;

    @Override
    @Transactional
    public PrecheckResult createInitial(ExamineeDevice device) {
        return precheckResultRepository.save(PrecheckResult.create(device));
    }

    @Override
    @Transactional
    public PrecheckResponseDto.StepResult saveBattery(Integer examineeId, Integer deviceId, PrecheckRequestDto.Battery request) {
        PrecheckResult precheck = findPrecheckAndValidate(examineeId, deviceId);
        precheck.updateBattery(request.batteryOptimizationOff(), request.deviceStatus());
        return PrecheckResponseDto.StepResult.from(precheckResultRepository.save(precheck));
    }

    @Override
    @Transactional
    public PrecheckResponseDto.StepResult saveIdentity(Integer examineeId, Integer deviceId, PrecheckRequestDto.Identity request) {
        PrecheckResult precheck = findPrecheckAndValidate(examineeId, deviceId);

        Examinee examinee = examineeRepository.findByIdAndDeletedFalse(examineeId)
                .orElseThrow(() -> new BusinessException(ErrorCode.EXAMINEE_NOT_FOUND));
        boolean identityVerified = examinee.getName().trim().equalsIgnoreCase(request.extractedName().trim());

        precheck.updateIdentity(identityVerified);
        return PrecheckResponseDto.StepResult.from(precheckResultRepository.save(precheck));
    }

    @Override
    @Transactional
    public PrecheckResponseDto.StepResult saveEnvironment(Integer examineeId, Integer deviceId, PrecheckRequestDto.Environment request) {
        PrecheckResult precheck = findPrecheckAndValidate(examineeId, deviceId);
        precheck.updateEnvironment(request.environmentVerified());
        return PrecheckResponseDto.StepResult.from(precheckResultRepository.save(precheck));
    }

    @Override
    @Transactional
    public PrecheckResponseDto.StepResult saveCamera(Integer examineeId, Integer deviceId, PrecheckRequestDto.Camera request) {
        PrecheckResult precheck = findPrecheckAndValidate(examineeId, deviceId);
        precheck.updateCamera(request.cameraPositionVerified());
        return PrecheckResponseDto.StepResult.from(precheckResultRepository.save(precheck));
    }

    @Override
    public PrecheckResponseDto.Detail get(Integer examineeId, Integer deviceId) {
        ExamineeDevice device = findDeviceAndValidateOwner(examineeId, deviceId);
        PrecheckResult precheck = precheckResultRepository
                .findTopByDevice_IdAndDeletedFalseOrderByCreatedAtDesc(device.getId())
                .orElseThrow(() -> new BusinessException(ErrorCode.PRECHECK_NOT_FOUND));
        return PrecheckResponseDto.Detail.from(precheck);
    }

    // 소유자 검증 + 최신 precheck 조회를 한 번에 처리
    private PrecheckResult findPrecheckAndValidate(Integer examineeId, Integer deviceId) {
        ExamineeDevice device = findDeviceAndValidateOwner(examineeId, deviceId);
        return precheckResultRepository
                .findTopByDevice_IdAndDeletedFalseOrderByCreatedAtDesc(device.getId())
                .orElseThrow(() -> new BusinessException(ErrorCode.PRECHECK_NOT_FOUND));
    }

    private ExamineeDevice findDeviceAndValidateOwner(Integer examineeId, Integer deviceId) {
        ExamineeDevice device = deviceRepository.findByIdAndDeletedFalse(deviceId)
                .orElseThrow(() -> new BusinessException(ErrorCode.DEVICE_NOT_FOUND));
        if (!device.getExaminee().getId().equals(examineeId))
            throw new BusinessException(ErrorCode.AUTH_FORBIDDEN);
        return device;
    }
}
