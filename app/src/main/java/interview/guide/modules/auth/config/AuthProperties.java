package interview.guide.modules.auth.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app.auth")
public class AuthProperties {

  private Jwt jwt = new Jwt();
  private VerificationCode verificationCode = new VerificationCode();
  private Mail mail = new Mail();

  @Data
  public static class Jwt {
    private String secret = "change-me-in-production-use-long-random-string";
    private long expirationMs = 86_400_000L;
  }

  @Data
  public static class VerificationCode {
    private int length = 6;
    private int ttlMinutes = 5;
    private int sendIntervalSeconds = 60;
    private int maxSendPerHourPerIp = 10;
  }

  @Data
  public static class Mail {
    private boolean enabled = true;
    private String from = "noreply@interview-guide.local";
  }
}
