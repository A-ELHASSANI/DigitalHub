package ma.digitalhub.identity.dto;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        int accessTokenTtlSeconds,
        UserDto user
) {
}
