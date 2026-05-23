package interview.guide.modules.auth.model;

public record AuthResponse(
    String token,
    String tokenType,
    long expiresIn,
    UserDTO user
) {
}
