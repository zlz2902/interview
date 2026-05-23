package interview.guide.modules.auth.service;

import interview.guide.common.exception.BusinessException;
import interview.guide.common.exception.ErrorCode;
import interview.guide.modules.auth.model.AuthResponse;
import interview.guide.modules.auth.model.LoginRequest;
import interview.guide.modules.auth.model.RegisterRequest;
import interview.guide.modules.auth.model.SendVerificationCodeRequest;
import interview.guide.modules.auth.model.UserDTO;
import interview.guide.modules.auth.model.UserEntity;
import interview.guide.modules.auth.model.VerificationPurpose;
import interview.guide.modules.auth.repository.UserRepository;
import interview.guide.modules.auth.security.AuthUserDetails;
import interview.guide.modules.auth.security.JwtService;
import interview.guide.modules.auth.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final EmailVerificationService emailVerificationService;
  private final JwtService jwtService;

  public void sendVerificationCode(SendVerificationCodeRequest request) {
    String email = normalizeEmail(request.email());
    if (request.purpose() == VerificationPurpose.REGISTER && userRepository.existsByEmailIgnoreCase(email)) {
      throw new BusinessException(ErrorCode.EMAIL_ALREADY_REGISTERED);
    }
    if (request.purpose() == VerificationPurpose.REGISTER) {
      emailVerificationService.sendRegisterCode(email);
    }
  }

  @Transactional
  public AuthResponse register(RegisterRequest request) {
    String email = normalizeEmail(request.email());
    if (userRepository.existsByEmailIgnoreCase(email)) {
      throw new BusinessException(ErrorCode.EMAIL_ALREADY_REGISTERED);
    }

    emailVerificationService.verifyRegisterCode(email, request.code());

    UserEntity user = UserEntity.builder()
        .email(email)
        .passwordHash(passwordEncoder.encode(request.password()))
        .build();
    UserEntity saved = userRepository.save(user);
    log.info("用户注册成功: userId={}, email={}", saved.getId(), maskEmail(email));
    return buildAuthResponse(saved);
  }

  public AuthResponse login(LoginRequest request) {
    String email = normalizeEmail(request.email());
    UserEntity user = userRepository.findByEmailIgnoreCase(email)
        .orElseThrow(() -> new BusinessException(ErrorCode.LOGIN_FAILED));

    if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
      throw new BusinessException(ErrorCode.LOGIN_FAILED);
    }

    log.info("用户登录成功: userId={}", user.getId());
    return buildAuthResponse(user);
  }

  public UserDTO getCurrentUser() {
    AuthUserDetails details = SecurityUtils.getCurrentUserDetails();
    return new UserDTO(details.getUserId(), details.getEmail());
  }

  private AuthResponse buildAuthResponse(UserEntity user) {
    String token = jwtService.generateToken(user.getId(), user.getEmail());
    return new AuthResponse(
        token,
        "Bearer",
        jwtService.getExpirationMs(),
        new UserDTO(user.getId(), user.getEmail())
    );
  }

  private String normalizeEmail(String email) {
    return email.trim().toLowerCase(Locale.ROOT);
  }

  private String maskEmail(String email) {
    int at = email.indexOf('@');
    if (at <= 1) {
      return "***";
    }
    return email.charAt(0) + "***" + email.substring(at);
  }
}
