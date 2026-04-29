package com.ssafy.anvi.web.global.mail;

import com.ssafy.anvi.web.global.exception.BusinessException;
import com.ssafy.anvi.web.global.exception.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class MailDispatcherTest {

    @Mock
    private MailService mailService;

    @InjectMocks
    private MailDispatcher mailDispatcher;

    @Test
    @DisplayName("정상 발송 시 MailService.sendExamineePin 을 그대로 위임 호출한다.")
    void dispatch_DelegatesToMailService() {
        ExamineePinMail mail = sampleMail();

        mailDispatcher.dispatchExamineePin(mail);

        verify(mailService, times(1)).sendExamineePin(mail);
    }

    @Test
    @DisplayName("MailService 가 BusinessException 을 던져도 dispatcher 는 swallow — 호출자로 전파되지 않는다.")
    void dispatch_BusinessExceptionSwallowed() {
        ExamineePinMail mail = sampleMail();
        willThrow(new BusinessException(ErrorCode.MAIL_SEND_FAILED))
                .given(mailService).sendExamineePin(any(ExamineePinMail.class));

        assertThatNoException().isThrownBy(() -> mailDispatcher.dispatchExamineePin(mail));
    }

    @Test
    @DisplayName("MailService 가 일반 RuntimeException 을 던져도 dispatcher 는 swallow.")
    void dispatch_RuntimeExceptionSwallowed() {
        ExamineePinMail mail = sampleMail();
        willThrow(new RuntimeException("smtp connection refused"))
                .given(mailService).sendExamineePin(any(ExamineePinMail.class));

        assertThatNoException().isThrownBy(() -> mailDispatcher.dispatchExamineePin(mail));
    }

    private static ExamineePinMail sampleMail() {
        return new ExamineePinMail(
                "examinee@s.com",
                "홍길동",
                "중간고사",
                "시험 안내",
                "http://localhost:9090/exam/uuid",
                LocalDateTime.of(2026, 5, 1, 8, 30),
                LocalDateTime.of(2026, 5, 1, 9, 0),
                "123456"
        );
    }
}
