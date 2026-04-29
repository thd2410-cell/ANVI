package com.ssafy.anvi.web.global.mail;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * 메일 발송을 백그라운드 스레드로 위임하는 dispatch 빈.
 *
 * 의도:
 *   - 호출자(ExamineeService 의 afterCommit 콜백)가 SMTP latency 에 잡히지 않도록 분리.
 *   - 발송 중 예외는 절대 호출자로 전파하지 않는다 — log.error 로만 기록 (HTTP 응답에 영향 X).
 *     PIN 은 이미 DB  저장된 상태이므로 감독관이 PIN 코드 재발급으로 수동 복구 가능.
 *
 * 인증 코드 메일은 1:1 동기 발송이 의도되므로 (회원가입/비밀번호 재설정 시
 * 즉시 실패를 사용자에게 표시해야 함) 이 dispatcher 를 거치지 않는다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MailDispatcher {

    private final MailService mailService;

    /**
     * 응시자 PIN 코드 메일을 mailExecutor 풀에서 비동기 발송한다.
     * 발송 중 어떤 예외가 발생해도 swallow + log.error.
     */
    @Async("mailExecutor")
    public void dispatchExamineePin(ExamineePinMail mail) {
        try {
            mailService.sendExamineePin(mail);
        } catch (Exception e) {
            log.error("[mail] examinee pin dispatch failed to={} examTitle={}",
                    mail.to(), mail.examTitle(), e);
        }
    }
}
