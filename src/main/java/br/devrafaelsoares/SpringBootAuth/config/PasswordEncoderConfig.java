package br.devrafaelsoares.SpringBootAuth.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@RequiredArgsConstructor
public class PasswordEncoderConfig {

    private final Argon2PasswordConfig argon2PasswordConfig;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new Argon2PasswordEncoder(
                argon2PasswordConfig.getSalt(),
                argon2PasswordConfig.getHash(),
                argon2PasswordConfig.getParallelism(),
                argon2PasswordConfig.getMemory(),
                argon2PasswordConfig.getIterations()
        );
    }

}
