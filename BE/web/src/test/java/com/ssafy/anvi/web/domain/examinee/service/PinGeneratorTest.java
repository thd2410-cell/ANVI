package com.ssafy.anvi.web.domain.examinee.service;

import com.ssafy.anvi.web.domain.examinee.repository.ExamineeRepository;
import com.ssafy.anvi.web.global.exception.BusinessException;
import com.ssafy.anvi.web.global.exception.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class PinGeneratorTest {

    @Mock
    private ExamineeRepository examineeRepository;

    @InjectMocks
    private PinGenerator pinGenerator;

    @Test
    @DisplayName("첫 시도에 충돌이 없으면 그 PIN 을 그대로 반환한다.")
    void generate_NoCollision_ReturnsPin() {
        // [Given] 어떤 PIN 이 나오든 unique
        given(examineeRepository.existsByExamIdAndPinCodeAndDeletedFalse(eq(1), anyString()))
                .willReturn(false);

        // [When]
        String pin = pinGenerator.generateUniqueWithinExam(1);

        // [Then]
        assertThat(pin).hasSize(6).matches("\\d{6}");
        verify(examineeRepository, times(1))
                .existsByExamIdAndPinCodeAndDeletedFalse(eq(1), anyString());
    }

    @Test
    @DisplayName("MAX_RETRIES(5) 회 모두 충돌하면 EXAMINEE_PIN_GENERATION_FAILED 를 던진다.")
    void generate_AllCollide_ThrowsPinGenerationFailed() {
        // [Given] 모든 시도가 충돌
        given(examineeRepository.existsByExamIdAndPinCodeAndDeletedFalse(eq(1), anyString()))
                .willReturn(true);

        // [When & Then]
        assertThatThrownBy(() -> pinGenerator.generateUniqueWithinExam(1))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.EXAMINEE_PIN_GENERATION_FAILED);

        // 정확히 5회 호출됐는지
        verify(examineeRepository, times(5))
                .existsByExamIdAndPinCodeAndDeletedFalse(eq(1), anyString());
    }
}
