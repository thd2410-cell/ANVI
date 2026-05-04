package com.ssafy.anvi.app.domain.device.service;

import com.ssafy.anvi.app.domain.device.dto.PrecheckRequestDto;
import com.ssafy.anvi.app.domain.device.dto.PrecheckResponseDto;
import com.ssafy.anvi.app.domain.device.entity.ExamineeDevice;
import com.ssafy.anvi.app.domain.device.entity.PrecheckResult;

public interface PrecheckService {
    PrecheckResult createInitial(ExamineeDevice device);

    PrecheckResponseDto.StepResult saveBattery(Integer examineeId, Integer deviceId, PrecheckRequestDto.Battery request);
    PrecheckResponseDto.StepResult saveIdentity(Integer examineeId, Integer deviceId, PrecheckRequestDto.Identity request);
    PrecheckResponseDto.StepResult saveEnvironment(Integer examineeId, Integer deviceId, PrecheckRequestDto.Environment request);
    PrecheckResponseDto.StepResult saveCamera(Integer examineeId, Integer deviceId, PrecheckRequestDto.Camera request);

    PrecheckResponseDto.Detail get(Integer examineeId, Integer deviceId);
}
