package interview.guide.modules.auth.service;

import interview.guide.common.exception.BusinessException;
import interview.guide.common.exception.ErrorCode;
import interview.guide.modules.auth.config.AuthProperties;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailSendService {

  private final JavaMailSender mailSender;
  private final AuthProperties authProperties;

  @Value("${spring.mail.username:}")
  private String mailUsername;

  public void sendVerificationCode(String email, String code) {
    if (!authProperties.getMail().isEnabled() || mailUsername == null || mailUsername.isBlank()) {
      log.warn("SMTP 未配置或已禁用，验证码输出到日志: email={}, code={}", maskEmail(email), code);
      return;
    }

    try {
      MimeMessage message = mailSender.createMimeMessage();
      MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
      helper.setFrom(authProperties.getMail().getFrom());
      helper.setTo(email);
      helper.setSubject("【AI Interview】邮箱验证码");
      helper.setText(buildHtmlBody(code), true);
      mailSender.send(message);
      log.info("验证码邮件已发送: email={}", maskEmail(email));
    } catch (Exception e) {
      log.error("验证码邮件发送失败: email={}", maskEmail(email), e);
      throw new BusinessException(ErrorCode.EMAIL_SEND_FAILED);
    }
  }

  private String buildHtmlBody(String code) {
    return """
        <div style="font-family: Arial, sans-serif; line-height: 1.6;">
          <h2>AI Interview 邮箱验证</h2>
          <p>您正在注册 AI Interview 账号，验证码为：</p>
          <p style="font-size: 24px; font-weight: bold; letter-spacing: 4px;">%s</p>
          <p>验证码 5 分钟内有效，请勿泄露给他人。</p>
          <p style="color: #888;">如非本人操作，请忽略此邮件。</p>
        </div>
        """.formatted(code);
  }

  private String maskEmail(String email) {
    int at = email.indexOf('@');
    if (at <= 1) {
      return "***";
    }
    return email.charAt(0) + "***" + email.substring(at);
  }
}
