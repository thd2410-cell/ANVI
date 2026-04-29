package com.ssafy.anvi.app.domain.auth.controller;

import com.ssafy.anvi.app.domain.auth.controller.docs.AuthControllerDocs;
import com.ssafy.anvi.app.domain.auth.dto.AuthRequestDto;
import com.ssafy.anvi.app.domain.auth.dto.AuthResponseDto;
import com.ssafy.anvi.app.domain.auth.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/app/auth")
@RequiredArgsConstructor
public class AuthController implements AuthControllerDocs {
    private final AuthService authService;

    @Override
    @PostMapping("/{accessUrl}/login")
    public AuthResponseDto.Login login(String accessUrl, @Valid @RequestBody AuthRequestDto.Login request) {
        AuthResponseDto.Login response = authService.login(accessUrl, request);
        return response;
    }
}
