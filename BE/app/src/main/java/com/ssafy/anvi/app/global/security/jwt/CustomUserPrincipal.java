package com.ssafy.anvi.app.global.security.jwt;

import lombok.Getter;
import lombok.RequiredArgsConstructor;


// SecurityContext에 저장될 응시자 인증 객체
@Getter
@RequiredArgsConstructor
public class CustomUserPrincipal {
    private final Integer examineeId;
    private final Integer examId;
    private final String role;
}
