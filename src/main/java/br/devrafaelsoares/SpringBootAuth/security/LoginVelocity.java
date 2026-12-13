package br.devrafaelsoares.SpringBootAuth.security;

import br.devrafaelsoares.SpringBootAuth.config.RiskProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Objects;

@Slf4j
@Component
@RequiredArgsConstructor
public class LoginVelocity {

    private final StringRedisTemplate redis;
    private final RiskProperties riskProperties;

    public record Snapshot(
            long accountFailures,
            long networkFailures,
            long networkUsernames,
            long fingerprintUsernames,
            boolean attackMode
    ) {
        public static final Snapshot EMPTY = new Snapshot(0, 0, 0, 0, false);
    }

    public Snapshot snapshot(String username, ClientContext ctx) {
        try {
            long globalFailures = count("fail:global");
            long globalTotal = count("total:global");
            return new Snapshot(
                    count("fail:user:" + normalize(username)),
                    count("fail:net:" + ctx.network()),
                    size("users:net:" + ctx.network()),
                    size("users:hdr:" + ctx.headerHash()),
                    globalFailures >= riskProperties.getVelocity().getAttackMinFailures()
                            && globalFailures >= riskProperties.getVelocity().getAttackFailureRatio() * Math.max(globalTotal, 1)
            );
        } catch (DataAccessException e) {
            log.warn("Redis indisponível, risco calculado sem contadores: {}", e.getMessage());
            return Snapshot.EMPTY;
        }
    }

    public void recordAttempt() {
        safely(() -> increment("total:global"));
    }

    public void recordFailure(String username, ClientContext ctx) {
        safely(() -> {
            String user = normalize(username);
            increment("fail:global");
            increment("fail:user:" + user);
            increment("fail:net:" + ctx.network());
            addToSet("users:net:" + ctx.network(), user);
            addToSet("users:hdr:" + ctx.headerHash(), user);
        });
    }

    private long count(String key) {
        return Long.parseLong(Objects.requireNonNullElse(redis.opsForValue().get(key), "0"));
    }

    private long size(String key) {
        return Objects.requireNonNullElse(redis.opsForSet().size(key), 0L);
    }

    private void increment(String key) {
        if (Objects.equals(redis.opsForValue().increment(key), 1L)) {
            redis.expire(key, riskProperties.getWindow());
        }
    }

    private void addToSet(String key, String member) {
        redis.opsForSet().add(key, member);
        redis.expire(key, riskProperties.getWindow());
    }

    private static String normalize(String username) {
        return username.trim().toLowerCase(Locale.ROOT);
    }

    private static void safely(Runnable action) {
        try {
            action.run();
        } catch (DataAccessException e) {
            log.warn("Redis indisponível, contador não registrado: {}", e.getMessage());
        }
    }

}
