package com.ssafy.anvi.web.domain.examinee.service;

import com.ssafy.anvi.web.domain.examinee.repository.ExamineeRepository;
import com.ssafy.anvi.web.global.exception.BusinessException;
import com.ssafy.anvi.web.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * 시험별로 유일한 6자리 PIN 코드 생성기.
 *
 * 한계:
 *   - existsByExamIdAndPinCodeAndDeletedFalse → save 사이는 TOCTOU race window 가 존재한다.
 *     동일 시험에 동시 등록이 들어오면 같은 PIN 이 발급될 가능성이 0 이 아니다 (1/1,000,000 × 동시성).
 *   - 항구적 해결책은 (exam_id, pin_code) DB UNIQUE 제약 + DataIntegrityViolationException catch 후 재시도.
 *     해당 chore PR 머지 시 본 클래스에 catch 분기를 추가한다.
 *   - 그 전까지는 candidate collision 발생 시 log.warn 으로 운영팀이 빈도를 모니터링.
 *
 * 마진: 6자리 PIN 공간(1,000,000개)에서 일반적인 시험 규모라면 5회 재시도로 충분히 낮은 충돌 확률을 기대한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PinGenerator {

    private static final int MAX_RETRIES = 5;
    private static final int PIN_RANGE = 1_000_000;     // 000000 ~ 999999

    private final SecureRandom random = new SecureRandom();
    private final ExamineeRepository examineeRepository;

    public String generateUniqueWithinExam(Integer examId) {
        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            String pin = String.format("%06d", random.nextInt(PIN_RANGE));
            if (!examineeRepository.existsByExamIdAndPinCodeAndDeletedFalse(examId, pin)) {
                return pin;
            }
            log.warn("[pin] candidate collision examId={} attempt={}", examId, attempt);
        }
        throw new BusinessException(ErrorCode.EXAMINEE_PIN_GENERATION_FAILED);
    }
}
