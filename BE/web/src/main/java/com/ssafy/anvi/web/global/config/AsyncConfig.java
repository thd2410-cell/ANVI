package com.ssafy.anvi.web.global.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.ThreadPoolExecutor;

/**
 * 비동기 실행 인프라 설정.
 *
 * 풀 종류:
 *   - mailExecutor: 응시자 PIN 안내 메일 등 일반 메일 발송.
 *   - reportExecutor: 응시자별 PDF 리포트 생성 + 첨부 메일 발송. PDF 비용 차이로 풀 분리.
 *
 * 설계 의도:
 *   - HTTP 요청 스레드(Tomcat 워커)가 메일 발송 latency에 잡히지 않도록 별도 풀로 분리.
 *   - corePoolSize 작게 잡아 SMTP burst를 자연스럽게 throttle.
 *     큰 풀(예: 50)이면 Gmail/SES가 즉시 차단할 수 있다.
 *   - 큐가 가득 차면 CallerRunsPolicy로 호출 스레드에서 직접 실행 — 메일 손실 방지.
 */
@Configuration
@EnableAsync
public class AsyncConfig {

    @Bean(name = "mailExecutor")
    public ThreadPoolTaskExecutor mailExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(2);
        executor.setQueueCapacity(1000);
        executor.setThreadNamePrefix("mail-");
        // 큐 가득 시 호출 스레드에서 동기 실행 — 손실은 막되 burst 도 막음
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.initialize();
        return executor;
    }

    /**
     * 응시자 리포트(PDF 생성 + 첨부 메일) 전용 풀.
     * 시험 1회당 응시자 100명 미만 가정. corePoolSize=2로 SMTP burst 회피, queue=500으로 burst 수용.
     */
    @Bean(name = "reportExecutor")
    public ThreadPoolTaskExecutor reportExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(500);
        executor.setThreadNamePrefix("report-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.initialize();
        return executor;
    }
}
