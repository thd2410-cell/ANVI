package com.ssafy.anvi.web.global.mail;

import com.ssafy.anvi.web.global.exception.BusinessException;
import com.ssafy.anvi.web.global.exception.ErrorCode;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.UnsupportedEncodingException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class MailService {

    @SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
    private final JavaMailSender mailSender;
    private final MailProperties mailProperties;

    public void sendVerificationCode(String to, String code, int ttlSeconds) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setFrom(mailProperties.from(), mailProperties.fromName());
            helper.setTo(to);
            helper.setSubject("[ANVI] 이메일 인증 코드");
            helper.setText(buildHtml(code, ttlSeconds), true);
            mailSender.send(message);
        } catch (MessagingException | UnsupportedEncodingException | MailException e) {
            log.error("mail send failed to={}", to, e);
            throw new BusinessException(ErrorCode.MAIL_SEND_FAILED);
        }
    }

    /**
     * 응시자 리포트 PDF 첨부 메일 발송.
     * SMTP 전송 실패 시 BusinessException(MAIL_SEND_FAILED)를 throw
     */
    public void sendExamineeReport(ExamineeReportMail mail) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            // multipart=true 첨부 가능
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(mailProperties.from(), mailProperties.fromName());
            helper.setTo(mail.to());
            helper.setSubject("[ANVI] 시험 리포트 안내 — " + nullSafe(mail.examTitle()));
            helper.setText(buildExamineeReportHtml(mail), true);
            helper.addAttachment(mail.pdfFileName(),
                    new ByteArrayResource(mail.pdfBytes()), "application/pdf");
            mailSender.send(message);
        } catch (MessagingException | UnsupportedEncodingException | MailException e) {
            log.error("[report] mail send failed to={}", mail.to(), e);
            throw new BusinessException(ErrorCode.MAIL_SEND_FAILED);
        }
    }

    /**
     * 응시자 리포트 안내 본문 HTML.
     * 본문에는 PDF가 첨부되어 있다는 안내 + 이의 제기 회신 가능한 감독관 이메일 표기.
     */
    private String buildExamineeReportHtml(ExamineeReportMail mail) {
        String safeName = nullSafe(mail.examineeName());
        String safeTitle = nullSafe(mail.examTitle());
        String safeProctorName = nullSafe(mail.proctorName());
        String safeProctorEmail = nullSafe(mail.proctorEmail());
        return """
                <div style="background-color: #E6F1FB; padding: 50px 20px; font-family: 'Apple SD Gothic Neo', 'Malgun Gothic', sans-serif; text-align: center;">
                  <div style="max-width: 540px; margin: 0 auto; background-color: #ffffff; border-radius: 12px; overflow: hidden; box-shadow: 0 4px 10px rgba(0,0,0,0.05); border: 1px solid #DDDDDD;">
                    <div style="background-color: #1F5F97; padding: 24px;">
                      <h2 style="color: #ffffff; margin: 0; font-size: 24px; font-weight: bold; letter-spacing: 1px;">ANVI</h2>
                    </div>
                    <div style="padding: 36px 30px; text-align: left;">
                      <h3 style="margin: 0 0 16px 0; color: #333333; font-size: 20px;">시험 리포트 안내</h3>
                      <p style="color: #555555; font-size: 15px; line-height: 1.6; margin: 0 0 18px 0;">
                        <b>%s</b>님, 안녕하세요.<br>
                        <b>%s</b> 시험 결과 리포트가 첨부되어 있습니다. 첨부된 PDF 파일을 확인해 주세요.
                      </p>
                      <p style="color: #555555; font-size: 14px; line-height: 1.6; margin: 0 0 18px 0;">
                        리포트 결과에 대한 이의가 있으신 경우, 아래 감독관 이메일로 직접 회신 부탁드립니다.
                      </p>
                      <div style="background-color: #F7F9FC; border-radius: 8px; padding: 14px 18px; margin-bottom: 20px;">
                        <p style="margin: 4px 0; color: #444; font-size: 14px;"><b>감독관</b> : %s</p>
                        <p style="margin: 4px 0; color: #444; font-size: 14px;"><b>회신 이메일</b> : %s</p>
                      </div>
                      <p style="color: #888888; font-size: 12px; margin-top: 25px; border-top: 1px solid #F7F7F8; padding-top: 20px;">
                        본 메일은 발신 전용입니다. 이의 제기는 위 감독관 이메일로 회신해 주세요.
                      </p>
                    </div>
                  </div>
                </div>
                """.formatted(safeName, safeTitle, safeProctorName, safeProctorEmail);
    }

    /**
     * 응시자 PIN 발송. SMTP 전송 실패 시 BusinessException(MAIL_SEND_FAILED) 를 throw 한다.
     * 로그는 호출자(MailDispatcher) 가 컨텍스트 정보와 함께 기록 — 여기서는 따로 남기지 않아 중복을 방지.
     */
    public void sendExamineePin(ExamineePinMail mail) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setFrom(mailProperties.from(), mailProperties.fromName());
            helper.setTo(mail.to());
            helper.setSubject("[ANVI] 시험 응시 PIN 코드 안내 — " + nullSafe(mail.examTitle()));
            helper.setText(buildExamineePinHtml(mail), true);
            mailSender.send(message);
        } catch (MessagingException | UnsupportedEncodingException | MailException e) {
            throw new BusinessException(ErrorCode.MAIL_SEND_FAILED);
        }
    }

    /**
     * 본문 HTML 조립. 시험 설명 / 입장 일정 / 접속 URL 섹션은 각각 nullable 값에 따라 동적으로 포함된다.
     */
    private String buildExamineePinHtml(ExamineePinMail mail) {
        String safeName = nullSafe(mail.examineeName());
        String safeTitle = nullSafe(mail.examTitle());
        String descriptionBlock = buildDescriptionBlock(mail.examDescription());
        String scheduleBlock = buildScheduleBlock(mail.admissionStartAt(), mail.scheduledStart());
        String accessUrlBlock = buildAccessUrlBlock(mail.accessUrl());

        return """
                <div style="background-color: #E6F1FB; padding: 50px 20px; font-family: 'Apple SD Gothic Neo', 'Malgun Gothic', sans-serif; text-align: center;">
                  <div style="max-width: 540px; margin: 0 auto; background-color: #ffffff; border-radius: 12px; overflow: hidden; box-shadow: 0 4px 10px rgba(0,0,0,0.05); border: 1px solid #DDDDDD;">

                    <div style="background-color: #1F5F97; padding: 24px;">
                      <h2 style="color: #ffffff; margin: 0; font-size: 24px; font-weight: bold; letter-spacing: 1px;">ANVI</h2>
                    </div>

                    <div style="padding: 36px 30px;">
                      <h3 style="margin: 0 0 16px 0; color: #333333; font-size: 20px;">시험 응시 PIN 코드 안내</h3>
                      <p style="color: #555555; font-size: 15px; line-height: 1.6; margin: 0 0 24px 0;">
                        <b>%s</b>님, 안녕하세요.<br>
                        <b>%s</b>에 응시자로 등록되었습니다.<br>
                        아래 정보를 확인하시고 시험 시작 전에 ANVI 앱으로 입장해 주세요.
                      </p>

                      %s
                      %s

                      <h4 style="margin: 0 0 8px 0; color: #1F5F97; font-size: 14px; text-align: left;">PIN 코드</h4>
                      <div style="background-color: #F2F2F2; border: 2px solid #1F5F97; border-radius: 8px; padding: 24px; margin-bottom: 12px;">
                        <span style="font-size: 36px; font-weight: bold; color: #1F5F97; letter-spacing: 8px;">%s</span>
                      </div>

                      <p style="color: #E74C3C; font-size: 14px; margin: 0 0 8px 0; font-weight: bold;">
                        * PIN 코드는 본인 외 타인에게 노출되지 않도록 주의해 주세요.
                      </p>

                      %s

                      <p style="color: #888888; font-size: 12px; margin-top: 25px; border-top: 1px solid #F7F7F8; padding-top: 20px;">
                        본인이 응시 등록을 요청하지 않은 경우, 이 메일을 무시하고 감독관에게 문의해 주세요.
                      </p>
                    </div>

                  </div>
                </div>
                """.formatted(safeName, safeTitle, descriptionBlock, scheduleBlock, mail.pinCode(), accessUrlBlock);
    }

    private String buildDescriptionBlock(String description) {
        if (description == null || description.isBlank()) return "";
        String safe = description.replace("\n", "<br>");
        return """
                <div style="background-color: #F7F9FC; border-radius: 8px; padding: 14px 18px; margin-bottom: 20px; text-align: left;">
                  <h4 style="margin: 0 0 8px 0; color: #1F5F97; font-size: 14px;">시험 안내</h4>
                  <p style="margin: 0; color: #444; font-size: 14px; line-height: 1.55;">%s</p>
                </div>
                """.formatted(safe);
    }

    private String buildScheduleBlock(LocalDateTime admissionStartAt, LocalDateTime scheduledStart) {
        if (scheduledStart == null) return "";
        String scheduledStr = formatDateTime(scheduledStart);
        String admissionLine = (admissionStartAt == null)
                ? ""
                : "<p style=\"margin: 4px 0; color: #444; font-size: 14px;\"><b>입장 가능</b> : %s 부터</p>"
                        .formatted(formatDateTime(admissionStartAt));
        return """
                <div style="background-color: #F7F9FC; border-radius: 8px; padding: 14px 18px; margin-bottom: 20px; text-align: left;">
                  <h4 style="margin: 0 0 10px 0; color: #1F5F97; font-size: 14px;">시험 일정</h4>
                  %s
                  <p style="margin: 4px 0; color: #444; font-size: 14px;"><b>시험 시작</b> : %s</p>
                  <p style="margin: 12px 0 0 0; color: #E74C3C; font-size: 14px; font-weight: bold;">
                    → <b>%s</b>까지 반드시 입장을 완료해 주세요.
                  </p>
                </div>
                """.formatted(admissionLine, scheduledStr, scheduledStr);
    }

    private String buildAccessUrlBlock(String accessUrl) {
        if (accessUrl == null || accessUrl.isBlank()) return "";
        // 노출은 라벨된 박스가 아닌 CTA 버튼. URL 자체는 노출하지 않고 "지금 앱에 접속하기" 라벨만 표시한다.
        return """
                <div style="text-align: center; margin: 8px 0 28px 0;">
                  <a href="%s" style="display: inline-block; background-color: #1F5F97; color: #ffffff; text-decoration: none; padding: 14px 36px; border-radius: 6px; font-size: 15px; font-weight: bold;">
                    지금 앱에 접속하기
                  </a>
                </div>
                """.formatted(accessUrl);
    }

    private static final DateTimeFormatter MAIL_DATETIME_FMT =
            DateTimeFormatter.ofPattern("yyyy년 M월 d일 (E) a h:mm", Locale.KOREAN);

    private static String formatDateTime(LocalDateTime dt) {
        return dt.format(MAIL_DATETIME_FMT);
    }

    private static String nullSafe(String s) {
        return s == null ? "" : s;
    }

    private String buildHtml(String code, int ttlSeconds) {
        int minutes = Math.max(1, ttlSeconds / 60);
        return """
                <div style="background-color: #E6F1FB; padding: 50px 20px; font-family: 'Apple SD Gothic Neo', 'Malgun Gothic', sans-serif; text-align: center;">
                  <div style="max-width: 500px; margin: 0 auto; background-color: #ffffff; border-radius: 12px; overflow: hidden; box-shadow: 0 4px 10px rgba(0,0,0,0.05); border: 1px solid #DDDDDD;">
                    
                    <div style="background-color: #1F5F97; padding: 24px;">
                      <h2 style="color: #ffffff; margin: 0; font-size: 24px; font-weight: bold; letter-spacing: 1px;">ANVI</h2>
                    </div>
                    
                    <div style="padding: 40px 30px;">
                      <h3 style="margin: 0 0 20px 0; color: #333333; font-size: 20px;">이메일 인증 코드</h3>
                      <p style="color: #555555; font-size: 15px; line-height: 1.6; margin-bottom: 30px;">
                        안녕하세요!<br>
                        안전하고 공정한 시험 환경을 위한 <b>ANVI</b> 서비스입니다.<br>
                        아래의 인증 코드를 입력하여 절차를 완료해 주세요.
                      </p>
                      
                      <div style="background-color: #F2F2F2; border: 2px solid #1F5F97; border-radius: 8px; padding: 24px; margin-bottom: 30px;">
                        <span style="font-size: 36px; font-weight: bold; color: #1F5F97; letter-spacing: 8px;">%s</span>
                      </div>
                      
                      <p style="color: #E74C3C; font-size: 14px; margin: 0; font-weight: bold;">
                        * 보안을 위해 이 코드는 %d분 후에 만료됩니다.
                      </p>
                      <p style="color: #888888; font-size: 12px; margin-top: 25px; border-top: 1px solid #F7F7F8; padding-top: 20px;">
                        본인이 요청하지 않은 경우, 이 메일을 무시해 주세요.
                      </p>
                    </div>
                    
                  </div>
                </div>
                """.formatted(code, minutes);
    }
}
