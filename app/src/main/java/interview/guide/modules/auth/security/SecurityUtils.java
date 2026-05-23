package interview.guide.modules.auth.security;

import interview.guide.common.exception.BusinessException;
import interview.guide.common.exception.ErrorCode;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

  private SecurityUtils() {
  }

  public static Long getCurrentUserId() {
  return getCurrentUserDetails().getUserId();
  }

  public static String getCurrentUserEmail() {
    return getCurrentUserDetails().getEmail();
  }

  public static String getCurrentUserIdAsString() {
    return String.valueOf(getCurrentUserId());
  }

  public static AuthUserDetails getCurrentUserDetails() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication == null || !(authentication.getPrincipal() instanceof AuthUserDetails details)) {
      throw new BusinessException(ErrorCode.UNAUTHORIZED, "请先登录");
    }
    return details;
  }

  public static boolean isAuthenticated() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    return authentication != null && authentication.getPrincipal() instanceof AuthUserDetails;
  }
}
