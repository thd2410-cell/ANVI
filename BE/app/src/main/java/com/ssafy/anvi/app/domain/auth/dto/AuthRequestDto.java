package com.ssafy.anvi.app.domain.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class AuthRequestDto {

    // POST /api/v1/app/auth/login 요청 Body
    @Schema(description = "PIN 로그인 요청", name = "AuthLoginRequest")
    public record Login(
            @Schema(description = "응시자 개인 PIN 6자리", example = "482931")
            @NotBlank(message = "PIN 코드는 필수입니다.")
            @Pattern(regexp = "\\d{6}", message = "PIN 코드의 형식이 올바르지 않습니다.")
            String pinCode
    ) {}
}
