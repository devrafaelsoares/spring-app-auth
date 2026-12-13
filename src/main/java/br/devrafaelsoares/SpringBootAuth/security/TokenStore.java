package br.devrafaelsoares.SpringBootAuth.security;

import br.devrafaelsoares.SpringBootAuth.config.JwtProperties;
import br.devrafaelsoares.SpringBootAuth.domain.user.User;
import com.auth0.jwt.interfaces.DecodedJWT;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class TokenStore {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final StringRedisTemplate redis;
    private final JwtProperties jwtProperties;

    public String issueRefreshToken(User user) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        redis.opsForValue().set(refreshKey(token), user.getId().toString(), jwtProperties.getRefreshExpiration());
        return token;
    }

    public Optional<UUID> consumeRefreshToken(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(redis.opsForValue().getAndDelete(refreshKey(token))).map(UUID::fromString);
    }

    public void revokeRefreshToken(String token) {
        if (token != null && !token.isBlank()) {
            redis.delete(refreshKey(token));
        }
    }

    public void revokeAccessToken(DecodedJWT jwt) {
        Duration remaining = Duration.between(Instant.now(), jwt.getExpiresAtAsInstant());
        if (jwt.getId() != null && remaining.isPositive()) {
            redis.opsForValue().set(revokedKey(jwt.getId()), "1", remaining);
        }
    }

    public boolean isRevoked(DecodedJWT jwt) {
        if (jwt.getId() == null) {
            return true;
        }
        try {
            return Boolean.TRUE.equals(redis.hasKey(revokedKey(jwt.getId())));
        } catch (DataAccessException e) {
            log.warn("Redis indisponível, revogação de token não verificada: {}", e.getMessage());
            return false;
        }
    }

    private static String refreshKey(String token) {
        return "session:refresh:" + ClientContext.sha256(token);
    }

    private static String revokedKey(String jti) {
        return "session:revoked:" + jti;
    }

}
