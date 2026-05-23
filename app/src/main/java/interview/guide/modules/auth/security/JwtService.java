package interview.guide.modules.auth.security;

import interview.guide.common.exception.BusinessException;
import interview.guide.common.exception.ErrorCode;
import interview.guide.modules.auth.config.AuthProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Slf4j
@Service
public class JwtService {

  private final AuthProperties authProperties;
  private final SecretKey secretKey;

  public JwtService(AuthProperties authProperties) {
    this.authProperties = authProperties;
    this.secretKey = buildKey(authProperties.getJwt().getSecret());
  }

  public String generateToken(Long userId, String email) {
    long now = System.currentTimeMillis();
    long expirationMs = authProperties.getJwt().getExpirationMs();
    Date issuedAt = new Date(now);
    Date expiresAt = new Date(now + expirationMs);

    return Jwts.builder()
        .subject(email)
        .claim("userId", userId)
        .claim("email", email)
        .issuedAt(issuedAt)
        .expiration(expiresAt)
        .signWith(secretKey)
        .compact();
  }

  public AuthUserDetails parseToken(String token, AuthUserDetailsService userDetailsService) {
    try {
      Claims claims = Jwts.parser()
          .verifyWith(secretKey)
          .build()
          .parseSignedClaims(token)
          .getPayload();

      Number userIdNumber = claims.get("userId", Number.class);
      if (userIdNumber == null) {
        throw new BusinessException(ErrorCode.AUTH_TOKEN_INVALID);
      }
      return userDetailsService.loadByUserId(userIdNumber.longValue());
    } catch (BusinessException e) {
      throw e;
    } catch (Exception e) {
      log.debug("JWT 解析失败: {}", e.getMessage());
      throw new BusinessException(ErrorCode.AUTH_TOKEN_INVALID, "登录已失效，请重新登录");
    }
  }

  public long getExpirationMs() {
    return authProperties.getJwt().getExpirationMs();
  }

  private SecretKey buildKey(String secret) {
    byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
    if (keyBytes.length < 32) {
      byte[] padded = new byte[32];
      System.arraycopy(keyBytes, 0, padded, 0, keyBytes.length);
      keyBytes = padded;
    }
    return Keys.hmacShaKeyFor(keyBytes);
  }
}
