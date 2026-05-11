package com.ssafy.anvi.web.global.mail;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * 응시자 리포트(PDF 첨부) 메일을 reportExecutor 풀에서 비동기 발송하는 dispatch 빈.
 *
 * 의도:
 *   - PIN 메일용 mailExecutor와 분리 — PDF 생성 + 첨부 비용이 크므로 PIN 메일 latency를 보호.
 *   - 발송 중 예외는 절대 호출자로 전파하지 않는다.
 *     ReportService가 응시자 1건 단위로 try/catch 하므로 dispatcher도 동일 정책.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReportMailDispatcher {

    private final MailService mailService;

    @Async("reportExecutor")
    public void dispatch(ExamineeReportMail mail) {
        try {
            mailService.sendExamineeReport(mail);
        } catch (Exception e) {
            log.error("[report] mail dispatch failed to={} fileName={}", mail.to(), mail.pdfFileName(), e);
        }
    }
}
