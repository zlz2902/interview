package interview.guide.modules.auth.service;

import interview.guide.common.exception.BusinessException;
import interview.guide.common.exception.ErrorCode;
import interview.guide.infrastructure.redis.RedisService;
import interview.guide.modules.auth.config.AuthProperties;
import interview.guide.modules.auth.model.VerificationPurpose;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailVerificationService {

  private static final String CODE_KEY_PREFIX = "auth:code:";
  private static final String SEND_LOCK_KEY_PREFIX = "auth:code:lock:";
  private static final String IP_HOURLY_KEY_PREFIX = "auth:code:ip:";

  private final RedisService redisService;
  private final AuthProperties authProperties;
  private final EmailSendService emailSendService;
  private final SecureRandom secureRandom = new SecureRandom();

  public void sendRegisterCode(String email) {
    String normalizedEmail = normalizeEmail(email);
    checkSendRateLimit(normalizedEmail);

    String code = generateCode();
    String codeKey = buildCodeKey(VerificationPurpose.REGISTER, normalizedEmail);
    Duration ttl = Duration.ofMinutes(authProperties.getVerificationCode().getTtlMinutes());
    redisService.set(codeKey, code, ttl);

    emailSendService.sendVerificationCode(normalizedEmail, code);
    setSendLock(normalizedEmail);
    incrementIpCounter();
    log.info("注册验证码已生成: email={}", maskEmail(normalizedEmail));
  }

  public void verifyRegisterCode(String email, String code) {
    String normalizedEmail = normalizeEmail(email);
    String codeKey = buildCodeKey(VerificationPurpose.REGISTER, normalizedEmail);
    String storedCode = redisService.get(codeKey);
    if (storedCode == null || !storedCode.equals(code.trim())) {
      throw new BusinessException(ErrorCode.VERIFICATION_CODE_INVALID);
    }
    redisService.delete(codeKey);
  }

  private void checkSendRateLimit(String email) {
    String lockKey = SEND_LOCK_KEY_PREFIX + email;
    if (redisService.exists(lockKey)) {
      throw new BusinessException(ErrorCode.VERIFICATION_CODE_SEND_TOO_FREQUENT);
    }

    String ip = resolveClientIp();
    String ipKey = IP_HOURLY_KEY_PREFIX + ip;
    Long count = redisService.get(ipKey);
    if (count != null && count >= authProperties.getVerificationCode().getMaxSendPerHourPerIp()) {
      throw new BusinessException(ErrorCode.VERIFICATION_CODE_SEND_TOO_FREQUENT, "发送次数过多，请稍后再试");
    }
  }

  private void setSendLock(String email) {
    Duration interval = Duration.ofSeconds(authProperties.getVerificationCode().getSendIntervalSeconds());
    redisService.set(SEND_LOCK_KEY_PREFIX + email, "1", interval);
  }

  private void incrementIpCounter() {
    String ipKey = IP_HOURLY_KEY_PREFIX + resolveClientIp();
    Long count = redisService.get(ipKey);
    if (count == null) {
      redisService.set(ipKey, 1L, Duration.ofHours(1));
    } else {
      redisService.set(ipKey, count + 1, Duration.ofHours(1));
    }
  }

  private String generateCode() {
    int length = authProperties.getVerificationCode().getLength();
    int bound = (int) Math.pow(10, length);
    int code = secureRandom.nextInt(bound);
    return String.format(Locale.ROOT, "%0" + length + "d", code);
  }

  private String buildCodeKey(VerificationPurpose purpose, String email) {
    return CODE_KEY_PREFIX + purpose.name().toLowerCase(Locale.ROOT) + ":" + email;
  }

  private String normalizeEmail(String email) {
    return email.trim().toLowerCase(Locale.ROOT);
  }

  private String resolveClientIp() {
    ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
    if (attributes == null) {
      return "unknown";
    }
    HttpServletRequest request = attributes.getRequest();
    String ip = request.getHeader("X-Forwarded-For");
    if (ip != null && !ip.isBlank()) {
      return ip.split(",")[0].trim();
    }
    ip = request.getHeader("X-Real-IP");
    if (ip != null && !ip.isBlank()) {
      return ip.trim();
    }
    return request.getRemoteAddr();
  }

  private String maskEmail(String email) {
    int at = email.indexOf('@');
    if (at <= 1) {
      return "***";
    }
    return email.charAt(0) + "***" + email.substring(at);
  }
}
