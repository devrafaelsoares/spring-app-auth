package br.devrafaelsoares.SpringBootAuth.security;

import br.devrafaelsoares.SpringBootAuth.config.RiskProperties;
import br.devrafaelsoares.SpringBootAuth.domain.user.LoginAttempt;
import br.devrafaelsoares.SpringBootAuth.domain.user.LoginAttempt.Outcome;
import br.devrafaelsoares.SpringBootAuth.domain.user.User;
import br.devrafaelsoares.SpringBootAuth.repositories.LoginAttemptRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class RiskEngine {

    public enum Decision { ALLOW, ALLOW_NOTIFY, STEP_UP, DENY }

    public record Assessment(int score, List<String> reasons, Decision decision) {}

    private final LoginAttemptRepository attempts;
    private final RiskProperties riskProperties;

    public Assessment assess(User user, ClientContext ctx, LoginVelocity.Snapshot velocity) {
        RiskProperties.Weights w = riskProperties.getWeights();
        RiskProperties.Velocity limits = riskProperties.getVelocity();
        List<String> reasons = new ArrayList<>();
        int score = 0;

        boolean knownDevice = isKnownDevice(user, ctx);
        if (knownDevice) {
            score += add(reasons, w.getKnownDevice(), "dispositivo conhecido");
        } else {
            score += add(reasons, w.getNewDevice(), "dispositivo novo");
        }

        boolean firstLogin = !attempts.existsByUserAndOutcomeNotAndTrustedTrue(user, Outcome.REGISTERED);
        if (firstLogin && attempts.existsByUserAndOutcomeAndBrowserAndOsAndNetwork(
                user, Outcome.REGISTERED, ctx.browser(), ctx.os(), ctx.network())) {
            score += add(reasons, w.getRegistrationContext(), "primeiro acesso no mesmo contexto do cadastro");
        }

        boolean knownBrowser = attempts.existsByUserAndBrowserAndTrustedTrue(user, ctx.browser());
        boolean knownOs = attempts.existsByUserAndOsAndTrustedTrue(user, ctx.os());
        if (knownBrowser && knownOs) {
            score += add(reasons, w.getHabitualBrowserOs(), "navegador e sistema habituais");
        } else {
            if (!knownBrowser) score += add(reasons, w.getNewBrowser(), "navegador novo");
            if (!knownOs) score += add(reasons, w.getNewOs(), "sistema operacional novo");
        }

        if (attempts.existsByUserAndNetworkAndTrustedTrue(user, ctx.network())) {
            score += add(reasons, w.getHabitualNetwork(), "rede habitual");
        } else {
            score += add(reasons, w.getNewNetwork(), "rede nova");
        }

        if (ctx.automation()) score += add(reasons, w.getAutomation(), "cliente automatizado");
        if (ctx.inconsistent()) score += add(reasons, w.getInconsistentHeaders(), "headers incoerentes com o navegador declarado");

        if (velocity.accountFailures() >= limits.getAccountFailuresAttack()) {
            score += add(reasons, w.getAccountUnderAttack(), "conta sob ataque");
        } else if (velocity.accountFailures() >= limits.getAccountFailuresWarning()) {
            score += add(reasons, w.getAccountFailures(), "falhas recentes na conta");
        }
        if (velocity.networkUsernames() >= limits.getNetworkUsernames()) score += add(reasons, w.getNetworkManyAccounts(), "rede testando várias contas");
        if (velocity.fingerprintUsernames() >= limits.getFingerprintUsernames()) score += add(reasons, w.getFingerprintManyAccounts(), "mesmo software testando várias contas");
        if (velocity.attackMode() && !knownDevice) score += add(reasons, w.getAttackMode(), "ataque em andamento no sistema");

        score = Math.max(score, 0);
        return new Assessment(score, reasons, decide(score));
    }

    public boolean blocksNetwork(ClientContext ctx, LoginVelocity.Snapshot velocity) {
        return velocity.networkFailures() >= riskProperties.getVelocity().getNetworkFailureCap()
                && (ctx.deviceHash() == null || !attempts.existsByDeviceHashAndTrustedTrue(ctx.deviceHash()));
    }

    public void record(User user, ClientContext ctx, Outcome outcome, Assessment assessment, String deviceHash) {
        attempts.save(LoginAttempt.builder()
                .user(user)
                .ip(ctx.ip())
                .network(ctx.network())
                .browser(ctx.browser())
                .os(ctx.os())
                .headerHash(ctx.headerHash())
                .deviceHash(deviceHash)
                .score(assessment == null ? 0 : assessment.score())
                .reasons(assessment == null ? null : String.join("; ", assessment.reasons()))
                .outcome(outcome)
                .trusted(outcome != Outcome.CHALLENGED && outcome != Outcome.DENIED)
                .build());
    }

    @Scheduled(cron = "${app.security.risk.retention-cron}")
    public void purgeOldAttempts() {
        int days = riskProperties.getRetentionDays();
        long removed = attempts.deleteByCreatedAtBefore(LocalDateTime.now().minusDays(days));
        log.info("Removidos {} registros de login com mais de {} dias", removed, days);
    }

    public boolean isKnownDevice(User user, ClientContext ctx) {
        return ctx.deviceHash() != null && attempts.existsByUserAndDeviceHashAndTrustedTrue(user, ctx.deviceHash());
    }

    private Decision decide(int score) {
        RiskProperties.Thresholds thresholds = riskProperties.getThresholds();
        if (!riskProperties.isEnforce()) return Decision.ALLOW;
        if (score >= thresholds.getDeny()) return Decision.DENY;
        if (score >= thresholds.getStepUp()) return Decision.STEP_UP;
        if (score >= thresholds.getNotify()) return Decision.ALLOW_NOTIFY;
        return Decision.ALLOW;
    }

    private static int add(List<String> reasons, int weight, String reason) {
        reasons.add(reason + " (" + (weight > 0 ? "+" : "") + weight + ")");
        return weight;
    }

}
