package br.devrafaelsoares.SpringBootAuth.security;

import br.devrafaelsoares.SpringBootAuth.config.RiskProperties;
import br.devrafaelsoares.SpringBootAuth.domain.user.LoginAttempt.Outcome;
import br.devrafaelsoares.SpringBootAuth.domain.user.User;
import br.devrafaelsoares.SpringBootAuth.repositories.LoginAttemptRepository;
import br.devrafaelsoares.SpringBootAuth.security.RiskEngine.Decision;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("RiskEngine: cenários de login")
class RiskEngineTest {

    private static final ClientContext CHROME_HOME = new ClientContext(
            "200.10.20.30", "c80a14/24", "Chrome", "Windows", "h1", false, false, "device-a");
    private static final ClientContext FIREFOX_HOME = new ClientContext(
            "200.10.20.30", "c80a14/24", "Firefox", "Windows", "h2", false, false, null);
    private static final ClientContext NEW_LAPTOP_ELSEWHERE = new ClientContext(
            "177.1.2.3", "b10102/24", "Safari", "macOS", "h3", false, false, null);
    private static final ClientContext PYTHON_BOT = new ClientContext(
            "45.9.8.7", "2d0908/24", "other", "other", "h4", true, false, null);

    private LoginAttemptRepository attempts;
    private RiskProperties properties;
    private RiskEngine engine;
    private final User user = User.builder().id(UUID.randomUUID()).build();

    @BeforeEach
    void setUp() {
        attempts = mock(LoginAttemptRepository.class);
        properties = RiskPropertiesFixture.defaults();
        engine = new RiskEngine(attempts, properties);
    }

    private void habitualHistory() {
        when(attempts.existsByUserAndOutcomeNotAndTrustedTrue(user, Outcome.REGISTERED)).thenReturn(true);
        when(attempts.existsByUserAndDeviceHashAndTrustedTrue(user, "device-a")).thenReturn(true);
        when(attempts.existsByUserAndBrowserAndTrustedTrue(user, "Chrome")).thenReturn(true);
        when(attempts.existsByUserAndOsAndTrustedTrue(user, "Windows")).thenReturn(true);
        when(attempts.existsByUserAndNetworkAndTrustedTrue(user, "c80a14/24")).thenReturn(true);
    }

    @Test
    @DisplayName("Primeiro login no mesmo contexto do cadastro entra direto")
    void firstLoginFromRegistrationContext() {
        when(attempts.existsByUserAndOutcomeAndBrowserAndOsAndNetwork(
                eq(user), eq(Outcome.REGISTERED), anyString(), anyString(), anyString())).thenReturn(true);
        when(attempts.existsByUserAndBrowserAndTrustedTrue(user, "Firefox")).thenReturn(true);
        when(attempts.existsByUserAndOsAndTrustedTrue(user, "Windows")).thenReturn(true);
        when(attempts.existsByUserAndNetworkAndTrustedTrue(user, "c80a14/24")).thenReturn(true);

        assertEquals(Decision.ALLOW, engine.assess(user, FIREFOX_HOME, LoginVelocity.Snapshot.EMPTY).decision());
    }

    @Test
    @DisplayName("Dispositivo conhecido entra direto")
    void knownDevice() {
        habitualHistory();
        assertEquals(Decision.ALLOW, engine.assess(user, CHROME_HOME, LoginVelocity.Snapshot.EMPTY).decision());
    }

    @Test
    @DisplayName("Troca de navegador na mesma rede entra, com aviso por e-mail")
    void browserSwitch() {
        habitualHistory();
        assertEquals(Decision.ALLOW_NOTIFY, engine.assess(user, FIREFOX_HOME, LoginVelocity.Snapshot.EMPTY).decision());
    }

    @Test
    @DisplayName("Navegador, sistema e rede novos pedem código por e-mail, não bloqueiam")
    void wholeNewContext() {
        habitualHistory();
        assertEquals(Decision.STEP_UP, engine.assess(user, NEW_LAPTOP_ELSEWHERE, LoginVelocity.Snapshot.EMPTY).decision());
    }

    @Test
    @DisplayName("Script com a senha certa vindo de rede nova é negado")
    void credentialStuffingBot() {
        habitualHistory();
        assertEquals(Decision.DENY, engine.assess(user, PYTHON_BOT, LoginVelocity.Snapshot.EMPTY).decision());
    }

    @Test
    @DisplayName("Dono com dispositivo conhecido entra mesmo com a conta sob ataque distribuído")
    void ownerDuringDistributedAttack() {
        habitualHistory();
        LoginVelocity.Snapshot attack = new LoginVelocity.Snapshot(300, 0, 0, 0, true);
        assertEquals(Decision.ALLOW, engine.assess(user, CHROME_HOME, attack).decision());
    }

    @Test
    @DisplayName("Rede saturada de falhas é barrada antes da senha, exceto com dispositivo confiável")
    void networkCap() {
        LoginVelocity.Snapshot saturated = new LoginVelocity.Snapshot(0, properties.getVelocity().getNetworkFailureCap(), 0, 0, false);
        when(attempts.existsByDeviceHashAndTrustedTrue("device-a")).thenReturn(true);

        assertEquals(true, engine.blocksNetwork(PYTHON_BOT, saturated));
        assertEquals(false, engine.blocksNetwork(CHROME_HOME, saturated));
    }

}
