package com.ssafy.anvi.app.domain.device.controller;

import com.ssafy.anvi.app.domain.device.controller.docs.HeartbeatControllerDocs;
import com.ssafy.anvi.app.domain.device.service.HeartbeatService;
import com.ssafy.anvi.app.global.security.jwt.CurrentUser;
import com.ssafy.anvi.app.global.security.jwt.CustomUserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/app/devices")
@RequiredArgsConstructor
public class HeartbeatController implements HeartbeatControllerDocs {
    private final HeartbeatService heartbeatService;

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("/{deviceId}/heartbeat")
    public void heartbeat(
            @CurrentUser CustomUserPrincipal principal,
            @PathVariable Integer deviceId) {

        heartbeatService.heartbeat(principal.getExamineeId(), deviceId);
    }
}
