package gn.apcare.api.auth.application;

import gn.apcare.api.auth.api.*;
import gn.apcare.api.auth.domain.RefreshToken;
import gn.apcare.api.auth.infrastructure.RefreshTokenRepository;
import gn.apcare.api.users.domain.User;
import gn.apcare.api.users.domain.UserStatus;
import gn.apcare.api.users.infrastructure.RoleRepository;
import gn.apcare.api.users.infrastructure.UserRepository;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository users;
    private final RoleRepository roles;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    public AuthService(UserRepository users, RoleRepository roles, RefreshTokenRepository refreshTokens,
            PasswordEncoder passwordEncoder, TokenService tokenService) {
        this.users = users;
        this.roles = roles;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        var phone = normalizePhone(request.phone());
        var email = normalizeEmail(request.email());
        if (users.existsByPhone(phone)) throw new AuthException("PHONE_ALREADY_USED", "Ce numéro de téléphone est déjà utilisé.");
        if (email != null && users.existsByEmailIgnoreCase(email)) throw new AuthException("EMAIL_ALREADY_USED", "Cette adresse email est déjà utilisée.");
        var clientRole = roles.findByCode("CLIENT").orElseThrow(() -> new IllegalStateException("Rôle CLIENT introuvable."));
        var user = users.save(new User(email, phone, passwordEncoder.encode(request.password()), request.firstName().trim(), request.lastName().trim(), clientRole));
        return createSession(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        var user = users.findByPhone(normalizePhone(request.phone()))
                .orElseThrow(() -> invalidCredentials());
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) throw invalidCredentials();
        ensureActive(user);
        return createSession(user);
    }

    @Transactional
    public AuthResponse refresh(String rawToken) {
        var token = refreshTokens.findByTokenHash(tokenService.hash(rawToken))
                .orElseThrow(() -> new AuthException("INVALID_REFRESH_TOKEN", "La session n’est plus valide."));
        if (token.getRevokedAt() != null || !token.getExpiresAt().isAfter(Instant.now())) {
            throw new AuthException("INVALID_REFRESH_TOKEN", "La session a expiré.");
        }
        token.revoke();
        ensureActive(token.getUser());
        return createSession(token.getUser());
    }

    @Transactional
    public void logout(String rawToken) {
        refreshTokens.findByTokenHash(tokenService.hash(rawToken)).ifPresent(RefreshToken::revoke);
    }

    @Transactional(readOnly = true)
    public UserResponse currentUser(String userId) {
        var user = users.findById(UUID.fromString(userId)).orElseThrow(() -> new AuthException("USER_NOT_FOUND", "Utilisateur introuvable."));
        ensureActive(user);
        return UserResponse.from(user);
    }

    private AuthResponse createSession(User user) {
        var rawRefreshToken = tokenService.newRefreshToken();
        refreshTokens.save(new RefreshToken(user, tokenService.hash(rawRefreshToken), tokenService.refreshExpiry()));
        return new AuthResponse(tokenService.accessToken(user), rawRefreshToken, tokenService.accessLifetimeSeconds(), UserResponse.from(user));
    }

    private void ensureActive(User user) {
        if (user.getStatus() != UserStatus.ACTIVE) throw new AuthException("ACCOUNT_DISABLED", "Ce compte n’est pas actif.");
    }

    private AuthException invalidCredentials() { return new AuthException("INVALID_CREDENTIALS", "Numéro de téléphone ou mot de passe incorrect."); }
    private String normalizePhone(String phone) { return phone.replace(" ", "").trim(); }
    private String normalizeEmail(String email) { return email == null || email.isBlank() ? null : email.trim().toLowerCase(Locale.ROOT); }
}
