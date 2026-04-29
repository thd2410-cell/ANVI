package com.ssafy.anvi.web.global.mail;

import java.time.LocalDateTime;

/**
 * MailService.sendExamineePin 의 입력 파라미터 묶음.
 * 인자 수가 많고 nullable 필드가 섞여 있어 record 로 분리한다.
 *
 * @param to                 수신 이메일 (정규화된 canonical 형태)
 * @param examineeName       응시자 이름
 * @param examTitle          시험 제목
 * @param examDescription    시험 설명. nullable — null/blank 면 본문에서 해당 섹션 생략.
 * @param accessUrl          응시 진입 URL (full URL — baseUrl + "/exam/" + token). nullable.
 * @param admissionStartAt   입장 허용 시작 일시. nullable — null 이면 "입장 가능" 문구 생략.
 * @param scheduledStart     시험 예정 시작 일시. 본문의 "X 까지 입장" 메시지의 기준 시각.
 * @param pinCode            응시자에게 발송할 6자리 PIN 코드.
 */
public record ExamineePinMail(
        String to,
        String examineeName,
        String examTitle,
        String examDescription,
        String accessUrl,
        LocalDateTime admissionStartAt,
        LocalDateTime scheduledStart,
        String pinCode
) {}
