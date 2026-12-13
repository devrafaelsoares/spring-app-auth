package br.devrafaelsoares.SpringBootAuth.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
@ConfigurationProperties(prefix = "app.security.confirmation")
@Getter
@Setter
public class ConfirmationProperties {

    private Duration ttl;
    private Duration resendInterval;

}
