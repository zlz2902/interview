package interview.guide.modules.auth;

import interview.guide.common.annotation.RateLimit;
import interview.guide.common.result.Result;
import interview.guide.modules.auth.model.AuthResponse;
import interview.guide.modules.auth.model.LoginRequest;
import interview.guide.modules.auth.model.RegisterRequest;
import interview.guide.modules.auth.model.SendVerificationCodeRequest;
import interview.guide.modules.auth.model.UserDTO;
import interview.guide.modules.auth.service.AuthService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Tag(name = "用户认证", description = "注册、登录与邮箱验证码")
public class AuthController {

  private final AuthService authService;

  @PostMapping("/api/auth/send-code")
  @RateLimit(dimension = RateLimit.Dimension.IP, count = 10)
  public Result<Void> sendVerificationCode(@Valid @RequestBody SendVerificationCodeRequest request) {
    authService.sendVerificationCode(request);
    return Result.success(null);
  }

  @PostMapping("/api/auth/register")
  @RateLimit(dimension = RateLimit.Dimension.IP, count = 5)
  public Result<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
    return Result.success(authService.register(request));
  }

  @PostMapping("/api/auth/login")
  @RateLimit(dimension = RateLimit.Dimension.IP, count = 20)
  public Result<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
    return Result.success(authService.login(request));
  }

  @GetMapping("/api/auth/me")
  public Result<UserDTO> me() {
    return Result.success(authService.getCurrentUser());
  }
}
