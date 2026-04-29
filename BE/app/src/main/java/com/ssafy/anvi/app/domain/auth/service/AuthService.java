package com.ssafy.anvi.app.domain.auth.service;

import com.ssafy.anvi.app.domain.auth.dto.AuthRequestDto;
import com.ssafy.anvi.app.domain.auth.dto.AuthResponseDto;

public interface AuthService {
    public AuthResponseDto.Login login(String accessUrl, AuthRequestDto.Login request);
}
