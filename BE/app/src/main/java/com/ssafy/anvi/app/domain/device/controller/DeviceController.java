package com.ssafy.anvi.app.domain.device.controller;

import com.ssafy.anvi.app.domain.device.controller.docs.DeviceControllerDocs;
import com.ssafy.anvi.app.domain.device.dto.DeviceRequestDto;
import com.ssafy.anvi.app.domain.device.dto.DeviceResponseDto;
import com.ssafy.anvi.app.domain.device.dto.PrecheckRequestDto;
import com.ssafy.anvi.app.domain.device.dto.PrecheckResponseDto;
import com.ssafy.anvi.app.domain.device.service.DeviceService;
import com.ssafy.anvi.app.domain.device.service.PrecheckService;
import com.ssafy.anvi.app.global.security.jwt.CurrentUser;
import com.ssafy.anvi.app.global.security.jwt.CustomUserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/app/devices")
@RequiredArgsConstructor
public class DeviceController implements DeviceControllerDocs {
    private final DeviceService deviceService;
    private final PrecheckService precheckService;

    @Override
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping
    public DeviceResponseDto.Register register(
            @CurrentUser CustomUserPrincipal principal,
            @Valid @RequestBody DeviceRequestDto.Register request
    ) {
        return deviceService.register(principal.getExamineeId(), principal.getExamId(), request);
    }

    @Override
    @PatchMapping("/{deviceId}/precheck/battery")
    public PrecheckResponseDto.StepResult saveBatteryPrecheck(
            @CurrentUser CustomUserPrincipal principal,
            @PathVariable Integer deviceId,
            @Valid @RequestBody PrecheckRequestDto.Battery request) {
        return precheckService.saveBattery(principal.getExamineeId(), deviceId, request);
    }

    @Override
    @PatchMapping("/{deviceId}/precheck/identity")
    public PrecheckResponseDto.StepResult saveIdentityPrecheck(
            @CurrentUser CustomUserPrincipal principal,
            @PathVariable Integer deviceId,
            @Valid @RequestBody PrecheckRequestDto.Identity request) {
        return precheckService.saveIdentity(principal.getExamineeId(), deviceId, request);
    }

    @Override
    @PatchMapping("/{deviceId}/precheck/environment")
    public PrecheckResponseDto.StepResult saveEnvironmentPrecheck(
            @CurrentUser CustomUserPrincipal principal,
            @PathVariable Integer deviceId,
            @Valid @RequestBody PrecheckRequestDto.Environment request) {
        return precheckService.saveEnvironment(principal.getExamineeId(), deviceId, request);
    }

    @Override
    @PatchMapping("/{deviceId}/precheck/camera")
    public PrecheckResponseDto.StepResult saveCameraPrecheck(
            @CurrentUser CustomUserPrincipal principal,
            @PathVariable Integer deviceId,
            @Valid @RequestBody PrecheckRequestDto.Camera request) {
        return precheckService.saveCamera(principal.getExamineeId(), deviceId, request);
    }

    @Override
    @GetMapping("/{deviceId}/precheck")
    public PrecheckResponseDto.Detail getPrecheck(
            @CurrentUser CustomUserPrincipal principal,
            @PathVariable Integer deviceId) {
        return precheckService.get(principal.getExamineeId(), deviceId);
    }

    @Override
    @PatchMapping("/{deviceId}/ai-delegate")
    public DeviceResponseDto.AiDelegate updateAiDelegate(
            @CurrentUser CustomUserPrincipal principal,
            @PathVariable Integer deviceId,
            @Valid @RequestBody DeviceRequestDto.UpdateAiDelegate request) {
        return deviceService.updateAiDelegate(principal.getExamineeId(), deviceId, request);
    }

    @Override
    @PostMapping("/{deviceId}/status")
    public DeviceResponseDto.StatusChanged updateStatus(
            @CurrentUser CustomUserPrincipal principal,
            @PathVariable Integer deviceId,
            @Valid @RequestBody DeviceRequestDto.UpdateStatus request) {
        return deviceService.updateStatus(principal.getExamineeId(), deviceId, request);
    }
}
