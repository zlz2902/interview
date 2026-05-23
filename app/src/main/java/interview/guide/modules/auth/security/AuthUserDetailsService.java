package interview.guide.modules.auth.security;

import interview.guide.common.exception.BusinessException;
import interview.guide.common.exception.ErrorCode;
import interview.guide.modules.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthUserDetailsService implements UserDetailsService {

  private final UserRepository userRepository;

  @Override
  public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
    return userRepository.findByEmailIgnoreCase(username)
        .map(AuthUserDetails::new)
        .orElseThrow(() -> new UsernameNotFoundException("用户不存在: " + username));
  }

  public AuthUserDetails loadByUserId(Long userId) {
    return userRepository.findById(userId)
        .map(AuthUserDetails::new)
        .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_TOKEN_INVALID, "用户不存在或已注销"));
  }
}
