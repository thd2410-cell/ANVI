package com.ssafy.anvi.web.domain.device.controller;

import com.ssafy.anvi.web.domain.device.controller.docs.DeviceControllerDocs;
import com.ssafy.anvi.web.domain.device.dto.DeviceResponseDto;
import com.ssafy.anvi.web.domain.device.service.DeviceService;
import com.ssafy.anvi.web.global.security.principal.CustomUserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Validated
public class DeviceController implements DeviceControllerDocs {

    private final DeviceService deviceService;

    @Override
    @GetMapping("/api/v1/web/examinee/{examineeId}/device")
    public DeviceResponseDto.Info getByExaminee(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Integer examineeId) {
        return deviceService.getByExaminee(principal.getUserId(), examineeId);
    }

    @Override
    @GetMapping("/api/v1/web/device/{deviceId}/status/history")
    public DeviceResponseDto.StatusHistory statusHistory(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Integer deviceId) {
        return deviceService.statusHistory(principal.getUserId(), deviceId);
    }
}
