package gn.apcare.api.auth.api;

public record AuthResponse(String accessToken, String refreshToken, long expiresIn, UserResponse user) {}
