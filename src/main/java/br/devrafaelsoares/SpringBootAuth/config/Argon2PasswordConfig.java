package br.devrafaelsoares.SpringBootAuth.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "app.security.argon2")
@Getter
@Setter
public class Argon2PasswordConfig {
    private int salt = 16;
    private int iterations = 2;
    private int parallelism = 1;
    private int hash = 4096;
    private int memory = 65536;
}
