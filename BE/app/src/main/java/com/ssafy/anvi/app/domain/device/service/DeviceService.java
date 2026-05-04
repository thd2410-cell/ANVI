package com.ssafy.anvi.app.domain.device.service;

import com.ssafy.anvi.app.domain.device.dto.DeviceRequestDto;
import com.ssafy.anvi.app.domain.device.dto.DeviceResponseDto;

public interface DeviceService {
    DeviceResponseDto.Register register(Integer examineeId, Integer examId, DeviceRequestDto.Register request);

    // AI 추론 자원 업데이트
    DeviceResponseDto.AiDelegate updateAiDelegate(Integer examineeId, Integer deviceId, DeviceRequestDto.UpdateAiDelegate request);

    // 기기 상태 변경
    // 상태 전이 유효성 검사 후 이력 INSERT, DEV_DIS/DEV_CMP 시 Redis 이벤트 발행
    DeviceResponseDto.StatusChanged updateStatus(Integer examineeId, Integer deviceId, DeviceRequestDto.UpdateStatus request);
}
