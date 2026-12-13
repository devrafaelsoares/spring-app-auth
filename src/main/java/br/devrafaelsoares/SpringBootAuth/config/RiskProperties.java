package br.devrafaelsoares.SpringBootAuth.config;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;

@Configuration
@ConfigurationProperties(prefix = "app.security.risk")
@Getter
@Setter
public class RiskProperties implements InitializingBean {

    private boolean enforce;
    private List<String> trustedProxies = new ArrayList<>();
    private Duration window;
    private int retentionDays;
    private Thresholds thresholds = new Thresholds();
    private Velocity velocity = new Velocity();
    private Weights weights = new Weights();
    private StepUp stepUp = new StepUp();
    private Lists lists = new Lists();

    @Setter(AccessLevel.NONE)
    private Map<String, String> browsers;
    @Setter(AccessLevel.NONE)
    private Map<String, String> operatingSystems;
    @Setter(AccessLevel.NONE)
    private List<String> automationAgents;
    @Setter(AccessLevel.NONE)
    private Set<String> ignoredHeaders;
    @Setter(AccessLevel.NONE)
    private List<Map.Entry<String, String>> requiredHeaders;

    @Getter
    @Setter
    public static class Thresholds {
        private int notify;
        private int stepUp;
        private int deny;
    }

    @Getter
    @Setter
    public static class Velocity {
        private long networkFailureCap;
        private long attackMinFailures;
        private double attackFailureRatio;
        private long accountFailuresWarning;
        private long accountFailuresAttack;
        private long networkUsernames;
        private long fingerprintUsernames;
    }

    @Getter
    @Setter
    public static class Weights {
        private int knownDevice;
        private int newDevice;
        private int registrationContext;
        private int habitualBrowserOs;
        private int newBrowser;
        private int newOs;
        private int habitualNetwork;
        private int newNetwork;
        private int automation;
        private int inconsistentHeaders;
        private int accountFailures;
        private int accountUnderAttack;
        private int networkManyAccounts;
        private int fingerprintManyAccounts;
        private int attackMode;
    }

    @Getter
    @Setter
    public static class StepUp {
        private Duration codeTtl;
        private int maxAttempts;
        private int maxChallenges;
    }

    @Getter
    @Setter
    public static class Lists {
        private Resource browsers;
        private Resource operatingSystems;
        private Resource automationAgents;
        private Resource ignoredHeaders;
        private Resource requiredHeaders;
    }

    @Override
    public void afterPropertiesSet() {
        browsers = toMap(pairs(lists.getBrowsers()));
        operatingSystems = toMap(pairs(lists.getOperatingSystems()));
        automationAgents = lines(lists.getAutomationAgents()).stream().map(s -> s.toLowerCase(Locale.ROOT)).toList();
        ignoredHeaders = new HashSet<>(lines(lists.getIgnoredHeaders()).stream().map(s -> s.toLowerCase(Locale.ROOT)).toList());
        requiredHeaders = pairs(lists.getRequiredHeaders());
    }

    private static Map<String, String> toMap(List<Map.Entry<String, String>> pairs) {
        Map<String, String> map = new LinkedHashMap<>();
        pairs.forEach(pair -> map.put(pair.getKey(), pair.getValue()));
        return Collections.unmodifiableMap(map);
    }

    private static List<Map.Entry<String, String>> pairs(Resource resource) {
        return lines(resource).stream()
                .map(line -> {
                    int separator = line.indexOf('=');
                    if (separator <= 0) {
                        throw new IllegalStateException("Linha inválida em " + resource.getDescription() + ": " + line);
                    }
                    return Map.entry(line.substring(0, separator).trim(), line.substring(separator + 1).trim());
                })
                .toList();
    }

    private static List<String> lines(Resource resource) {
        try {
            return new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8).lines()
                    .map(String::trim)
                    .filter(line -> !line.isEmpty())
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível ler " + resource.getDescription(), e);
        }
    }

}
