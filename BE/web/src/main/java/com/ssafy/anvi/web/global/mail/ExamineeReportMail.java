package com.ssafy.anvi.web.global.mail;

import lombok.Builder;

/**
 * MailService.sendExamineeReport의 입력 파라미터 묶음.
 * pdfBytes는 ExamineeReportRenderer가 생성한 byte[] — MailService가 ByteArrayResource로 감싸 첨부한다.
 *
 * @param to              수신 이메일
 * @param examineeName    응시자 이름
 * @param examTitle       시험 제목
 * @param proctorName     감독관 이름(이의 제기 회신용)
 * @param proctorEmail    감독관 이메일(이의 제기 회신 주소)
 * @param pdfFileName     첨부 PDF 파일명
 * @param pdfBytes        PDF 본문 byte[]
 */
@Builder
public record ExamineeReportMail(
        String to,
        String examineeName,
        String examTitle,
        String proctorName,
        String proctorEmail,
        String pdfFileName,
        byte[] pdfBytes
) {
}
