package br.devrafaelsoares.SpringBootAuth.security;

import br.devrafaelsoares.SpringBootAuth.config.CookieProperties;
import br.devrafaelsoares.SpringBootAuth.config.RiskProperties;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("ClientContextResolver")
class ClientContextResolverTest {

    private static final String CHROME_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Safari/537.36";

    private ClientContextResolver resolver(String... trustedProxies) {
        RiskProperties properties = RiskPropertiesFixture.defaults();
        properties.setTrustedProxies(List.of(trustedProxies));
        return new ClientContextResolver(new CookieProperties(), properties);
    }

    @Test
    @DisplayName("Ignora X-Forwarded-For quando a conexão não vem de um proxy confiável")
    void spoofedForwardedFor() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("45.9.8.7");
        request.addHeader("X-Forwarded-For", "1.1.1.1");

        assertEquals("45.9.8.7", resolver().clientIp(request));
    }

    @Test
    @DisplayName("Atrás de proxy confiável usa o primeiro IP da direita que não é proxy")
    void trustedProxy() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.0.0.2");
        request.addHeader("X-Forwarded-For", "1.1.1.1, 200.10.20.30, 10.0.0.1");

        assertEquals("200.10.20.30", resolver("10.0.0.1", "10.0.0.2").clientIp(request));
    }

    @Test
    @DisplayName("Agrupa IPv4 em /24 e IPv6 em /64")
    void network() {
        assertEquals("c80a14/24", ClientContextResolver.network("200.10.20.30"));
        assertEquals(ClientContextResolver.network("2001:db8:1:2::1"), ClientContextResolver.network("2001:db8:1:2:ffff::9"));
        assertEquals("unknown", ClientContextResolver.network("not-an-ip.example.com"));
    }

    @Test
    @DisplayName("Chrome sem Client Hints é marcado como incoerente; curl como automação")
    void spoofingSignals() {
        MockHttpServletRequest fakeChrome = new MockHttpServletRequest();
        fakeChrome.addHeader("User-Agent", CHROME_UA);
        fakeChrome.addHeader("Accept-Language", "pt-BR");
        fakeChrome.addHeader("Sec-Fetch-Mode", "cors");
        ClientContext fake = resolver().resolve(fakeChrome);
        assertEquals("Chrome", fake.browser());
        assertEquals("Windows", fake.os());
        assertTrue(fake.inconsistent());
        assertFalse(fake.automation());

        MockHttpServletRequest realChrome = new MockHttpServletRequest();
        realChrome.addHeader("User-Agent", CHROME_UA);
        realChrome.addHeader("Accept-Language", "pt-BR");
        realChrome.addHeader("Sec-Fetch-Mode", "cors");
        realChrome.addHeader("Sec-CH-UA", "\"Chromium\";v=\"120\"");
        realChrome.setCookies(new Cookie("device_id", "abc"));
        ClientContext real = resolver().resolve(realChrome);
        assertFalse(real.inconsistent());
        assertEquals(ClientContext.sha256("abc"), real.deviceHash());

        MockHttpServletRequest curl = new MockHttpServletRequest();
        curl.addHeader("User-Agent", "curl/8.4.0");
        assertTrue(resolver().resolve(curl).automation());
    }

}
