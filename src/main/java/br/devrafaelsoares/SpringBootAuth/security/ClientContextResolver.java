package br.devrafaelsoares.SpringBootAuth.security;

import br.devrafaelsoares.SpringBootAuth.config.CookieProperties;
import br.devrafaelsoares.SpringBootAuth.config.RiskProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.*;
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class ClientContextResolver {

    static final String OTHER = "other";
    private static final Pattern IPV4 = Pattern.compile("^\\d{1,3}(\\.\\d{1,3}){3}$");
    private static final Pattern IPV6 = Pattern.compile("^[0-9a-fA-F:.]*:[0-9a-fA-F:.]*$");

    private final CookieProperties cookieProperties;
    private final RiskProperties riskProperties;

    public ClientContext resolve(HttpServletRequest request) {
        String ua = Objects.requireNonNullElse(request.getHeader("User-Agent"), "");
        String ip = clientIp(request);
        String browser = match(ua, riskProperties.getBrowsers());
        String lowerUa = ua.toLowerCase(Locale.ROOT);

        return new ClientContext(
                ip,
                network(ip),
                browser,
                match(ua, riskProperties.getOperatingSystems()),
                headerHash(request, ua),
                ua.isBlank() || riskProperties.getAutomationAgents().stream().anyMatch(lowerUa::contains),
                !browser.equals(OTHER) && missesRequiredHeader(request, ua),
                deviceHash(request)
        );
    }

    String clientIp(HttpServletRequest request) {
        String remote = request.getRemoteAddr();
        String forwarded = request.getHeader("X-Forwarded-For");

        List<String> trustedProxies = riskProperties.getTrustedProxies();
        if (forwarded == null || !trustedProxies.contains(remote)) {
            return remote;
        }

        List<String> hops = Arrays.stream(forwarded.split(",")).map(String::trim).toList();
        for (int i = hops.size() - 1; i >= 0; i--) {
            String hop = hops.get(i);
            if (!trustedProxies.contains(hop)) {
                return isIpLiteral(hop) ? hop : remote;
            }
        }
        return remote;
    }

    static String network(String ip) {
        if (!isIpLiteral(ip)) {
            return "unknown";
        }
        try {
            byte[] addr = InetAddress.getByName(ip).getAddress();
            int prefixBytes = addr.length == 4 ? 3 : 8;
            return HexFormat.of().formatHex(addr, 0, prefixBytes) + (addr.length == 4 ? "/24" : "/64");
        } catch (UnknownHostException e) {
            return "unknown";
        }
    }

    static String match(String ua, Map<String, String> tokens) {
        return tokens.entrySet().stream()
                .filter(token -> ua.contains(token.getKey()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(OTHER);
    }

    private boolean missesRequiredHeader(HttpServletRequest request, String ua) {
        return riskProperties.getRequiredHeaders().stream()
                .filter(rule -> rule.getKey().equals("*") || ua.contains(rule.getKey()))
                .anyMatch(rule -> request.getHeader(rule.getValue()) == null);
    }

    private String headerHash(HttpServletRequest request, String ua) {
        StringJoiner names = new StringJoiner(",");
        Collections.list(request.getHeaderNames()).stream()
                .map(name -> name.toLowerCase(Locale.ROOT))
                .filter(name -> !riskProperties.getIgnoredHeaders().contains(name))
                .forEach(names::add);
        String raw = names + "|" + ua + "|" + request.getHeader("Accept-Language");
        return ClientContext.sha256(raw).substring(0, 16);
    }

    private String deviceHash(HttpServletRequest request) {
        if (request.getCookies() == null) {
            return null;
        }
        return Arrays.stream(request.getCookies())
                .filter(cookie -> cookieProperties.getDeviceName().equals(cookie.getName()))
                .map(Cookie::getValue)
                .filter(value -> !value.isBlank())
                .map(ClientContext::sha256)
                .findFirst()
                .orElse(null);
    }

    private static boolean isIpLiteral(String value) {
        return value != null && (IPV4.matcher(value).matches() || IPV6.matcher(value).matches());
    }

}
