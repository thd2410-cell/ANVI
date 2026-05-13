package com.ssafy.anvi.web.domain.precheck.controller;

import com.ssafy.anvi.web.domain.precheck.controller.docs.PrecheckControllerDocs;
import com.ssafy.anvi.web.domain.precheck.dto.PrecheckResponseDto;
import com.ssafy.anvi.web.domain.precheck.service.PrecheckService;
import com.ssafy.anvi.web.global.security.principal.CustomUserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/web")
@RequiredArgsConstructor
@Validated
public class PrecheckController implements PrecheckControllerDocs {

    private final PrecheckService precheckService;

    @Override
    @GetMapping("/examinee/{examineeId}/precheck")
    public PrecheckResponseDto.Result getByExaminee(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Integer examineeId) {
        return precheckService.getByExaminee(principal.getUserId(), examineeId);
    }
}
