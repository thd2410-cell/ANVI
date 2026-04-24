package com.ssafy.anvi.web.domain.auth.controller;

import com.ssafy.anvi.web.domain.auth.controller.docs.AuthControllerDocs;
import com.ssafy.anvi.web.domain.auth.dto.AuthRequestDto;
import com.ssafy.anvi.web.domain.auth.dto.AuthResponseDto;
import com.ssafy.anvi.web.domain.auth.service.AuthService;
import com.ssafy.anvi.web.domain.auth.service.RefreshCookieService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/web/auth")
@RequiredArgsConstructor
public class AuthController implements AuthControllerDocs {

    private final AuthService authService;
    private final RefreshCookieService refreshCookieService;

    @Override
    @PostMapping("/signup")
    public AuthResponseDto.SignUp signUp(@Valid @RequestBody AuthRequestDto.SignUp request) {
        return authService.signUp(request);
    }

    @Override
    @PostMapping("/login")
    public AuthResponseDto.Login login(
            @Valid @RequestBody AuthRequestDto.Login request,
            HttpServletResponse response) {
        AuthService.LoginResult result = authService.login(request);
        refreshCookieService.issue(response, result.refreshToken());
        return result.body();
    }

    @Override
    @PostMapping("/logout")
    public AuthResponseDto.Message logout(HttpServletRequest request, HttpServletResponse response) {
        String refreshToken = refreshCookieService.read(request);
        try {
            authService.logout(refreshToken);
        } finally {
            // 성공/실패와 무관하게 클라이언트 쿠키는 항상 폐기 (UX: 로그아웃 버튼은 반드시 세션이 사라진 상태로 종료)
            refreshCookieService.clear(response);
        }
        return AuthResponseDto.Message.of("로그아웃되었습니다.");
    }

    @Override
    @PostMapping("/refresh")
    public AuthResponseDto.Token refresh(HttpServletRequest request, HttpServletResponse response) {
        String refreshToken = refreshCookieService.read(request);
        try {
            AuthService.RefreshResult result = authService.refresh(refreshToken);
            refreshCookieService.issue(response, result.refreshToken());
            return result.body();
        } catch (RuntimeException e) {
            // 실패 시 오염된 쿠키를 잔존시키지 않는다.
            refreshCookieService.clear(response);
            throw e;
        }
    }

    @Override
    @PostMapping("/password/send-code")
    public AuthResponseDto.Message sendPasswordCode(
            @Valid @RequestBody AuthRequestDto.SendPasswordCode request) {
        authService.sendPasswordResetCode(request);
        return AuthResponseDto.Message.of("인증 코드가 전송되었습니다.");
    }

    @Override
    @PostMapping("/password/reset")
    public AuthResponseDto.Message resetPassword(
            @Valid @RequestBody AuthRequestDto.ResetPassword request,
            HttpServletResponse response) {
        authService.resetPassword(request);
        // 비밀번호 변경으로 모든 세션이 무효화됐으므로 클라이언트 쿠키도 함께 폐기
        refreshCookieService.clear(response);
        return AuthResponseDto.Message.of("비밀번호가 변경되었습니다.");
    }
}
