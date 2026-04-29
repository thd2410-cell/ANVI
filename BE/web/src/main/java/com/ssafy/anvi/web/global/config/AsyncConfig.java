package com.ssafy.anvi.web.global.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.ThreadPoolExecutor;

/**
 * 비동기 실행 인프라 설정.
 *
 * 현재 사용처: 응시자 PIN 안내 메일 발송의 백그라운드 처리.
 *
 * 설계 의도:
 *   - HTTP 요청 스레드(Tomcat 워커) 가 메일 발송 latency 에 잡히지 않도록 별도 풀로 분리.
 *   - corePoolSize=2 로 작게 잡아 SMTP burst 를 자연스럽게 throttle.
 *     큰 풀(예: 50) 이면 Gmail/SES 가 즉시 차단할 수 있다.
 *   - 큐가 가득 차면 CallerRunsPolicy 로 호출 스레드에서 직접 실행 — 메일 손실 방지.
 *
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
}
