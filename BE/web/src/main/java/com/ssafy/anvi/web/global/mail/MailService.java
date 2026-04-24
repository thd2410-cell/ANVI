package com.ssafy.anvi.web.global.mail;

import com.ssafy.anvi.web.global.exception.BusinessException;
import com.ssafy.anvi.web.global.exception.ErrorCode;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.UnsupportedEncodingException;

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
