package br.devrafaelsoares.SpringBootAuth.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("PasswordEncoderConfig: parâmetros do Argon2")
class PasswordEncoderConfigTest {

    @Test
    @DisplayName("o hash usa a memória e as iterações configuradas, cada uma no seu lugar")
    void appliesMemoryAndIterations() {
        Argon2PasswordConfig config = new Argon2PasswordConfig();
        config.setSalt(16);
        config.setHash(32);
        config.setParallelism(1);
        config.setMemory(8192);
        config.setIterations(2);

        PasswordEncoder encoder = new PasswordEncoderConfig(config).passwordEncoder();
        String encoded = encoder.encode("senha-forte-123");

        assertTrue(encoded.contains("m=8192,t=2,p=1"), "parâmetros gravados no hash: " + encoded);
        assertTrue(encoder.matches("senha-forte-123", encoded));
    }
}
