package com.ssafy.anvi.web.domain.proctor.controller;

import com.ssafy.anvi.web.domain.auth.service.RefreshCookieService;
import com.ssafy.anvi.web.domain.proctor.controller.docs.ProctorControllerDocs;
import com.ssafy.anvi.web.domain.proctor.dto.ProctorRequestDto;
import com.ssafy.anvi.web.domain.proctor.dto.ProctorResponseDto;
import com.ssafy.anvi.web.domain.proctor.service.ProctorService;
import com.ssafy.anvi.web.global.security.principal.CustomUserPrincipal;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/web/proctor")
@RequiredArgsConstructor
public class ProctorController implements ProctorControllerDocs {

    private final ProctorService proctorService;
    private final RefreshCookieService refreshCookieService;

    @Override
    @GetMapping("/me")
    public ProctorResponseDto.Profile getMe(@AuthenticationPrincipal CustomUserPrincipal principal) {
        return proctorService.getMe(principal.getUserId());
    }

    @Override
    @PatchMapping("/me")
    public ProctorResponseDto.Updated updateMe(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @Valid @RequestBody ProctorRequestDto.Update request) {
        return proctorService.updateMe(principal.getUserId(), request);
    }

    @Override
    @PatchMapping("/me/password")
    public ProctorResponseDto.Message changePassword(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @Valid @RequestBody ProctorRequestDto.ChangePassword request,
            HttpServletResponse response) {
        proctorService.changePassword(principal.getUserId(), request);
        // 비밀번호 변경으로 모든 세션이 폐기되었으므로 클라이언트 쿠키도 함께 폐기
        refreshCookieService.clear(response);
        return ProctorResponseDto.Message.of("비밀번호가 변경되었습니다.");
    }

    @Override
    @PostMapping("/me/withdraw/send-code")
    public ProctorResponseDto.Message sendWithdrawalCode(
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        proctorService.sendWithdrawalCode(principal.getUserId());
        return ProctorResponseDto.Message.of("탈퇴 인증 코드가 전송되었습니다.");
    }

    @Override
    @PostMapping("/me/withdraw")
    public ProctorResponseDto.Message withdraw(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @Valid @RequestBody ProctorRequestDto.Withdraw request,
            HttpServletResponse response) {
        proctorService.withdraw(principal.getUserId(), request);
        // 탈퇴 시 모든 세션이 폐기되었으므로 클라이언트 쿠키도 함께 폐기
        refreshCookieService.clear(response);
        return ProctorResponseDto.Message.of("회원 탈퇴가 완료되었습니다.");
    }
}
