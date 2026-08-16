package gn.apcare.api.auth.application;

import gn.apcare.api.users.domain.User;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;

@Service
public class TokenService {
    private final JwtEncoder jwtEncoder;
    private final Duration accessLifetime;
    private final Duration refreshLifetime;
    private final SecureRandom secureRandom = new SecureRandom();

    public TokenService(JwtEncoder jwtEncoder,
            @Value("${app.auth.access-token-minutes:15}") long accessMinutes,
            @Value("${app.auth.refresh-token-days:30}") long refreshDays) {
        this.jwtEncoder = jwtEncoder;
        this.accessLifetime = Duration.ofMinutes(accessMinutes);
        this.refreshLifetime = Duration.ofDays(refreshDays);
    }

    public String accessToken(User user) {
        var now = Instant.now();
        var claims = JwtClaimsSet.builder()
                .issuer("ap-care-api")
                .issuedAt(now)
                .expiresAt(now.plus(accessLifetime))
                .subject(user.getId().toString())
                .claim("roles", user.getRoles().stream().map(role -> role.getCode()).sorted().toList())
                .build();
        return jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    public String newRefreshToken() {
        var bytes = new byte[48];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public String hash(String token) {
        try {
            return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    public Instant refreshExpiry() { return Instant.now().plus(refreshLifetime); }
    public long accessLifetimeSeconds() { return accessLifetime.toSeconds(); }
}
