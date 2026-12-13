package br.devrafaelsoares.SpringBootAuth.security;

import br.devrafaelsoares.SpringBootAuth.config.RiskProperties;
import br.devrafaelsoares.SpringBootAuth.domain.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class StepUpChallenges {


    private static final SecureRandom RANDOM = new SecureRandom();

    private final StringRedisTemplate redis;
    private final RiskProperties riskProperties;

    public record Issued(String challengeId, String code) {}

    public Optional<Issued> issue(User user) {
        String countKey = "stepup:count:" + user.getId();
        Long issued = redis.opsForValue().increment(countKey);
        if (Objects.equals(issued, 1L)) {
            redis.expire(countKey, riskProperties.getWindow());
        }
        if (issued != null && issued > riskProperties.getStepUp().getMaxChallenges()) {
            return Optional.empty();
        }

        String challengeId = UUID.randomUUID().toString();
        String code = "%06d".formatted(RANDOM.nextInt(1_000_000));
        String key = key(challengeId);
        redis.opsForHash().putAll(key, Map.of(
                "user", user.getId().toString(),
                "code", ClientContext.sha256(code),
                "attempts", "0"));
        redis.expire(key, riskProperties.getStepUp().getCodeTtl());
        return Optional.of(new Issued(challengeId, code));
    }

    public Optional<UUID> verify(String challengeId, String code) {
        String key = key(challengeId);
        Object user = redis.opsForHash().get(key, "user");
        Object expected = redis.opsForHash().get(key, "code");
        if (user == null || expected == null || code == null) {
            return Optional.empty();
        }

        boolean matches = MessageDigest.isEqual(
                expected.toString().getBytes(StandardCharsets.UTF_8),
                ClientContext.sha256(code.trim()).getBytes(StandardCharsets.UTF_8));
        if (matches) {
            redis.delete(key);
            return Optional.of(UUID.fromString(user.toString()));
        }

        if (redis.opsForHash().increment(key, "attempts", 1) >= riskProperties.getStepUp().getMaxAttempts()) {
            redis.delete(key);
        }
        return Optional.empty();
    }

    private static String key(String challengeId) {
        return "stepup:challenge:" + challengeId;
    }

}
