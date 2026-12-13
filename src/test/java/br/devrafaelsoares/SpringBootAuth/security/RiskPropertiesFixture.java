package br.devrafaelsoares.SpringBootAuth.security;

import br.devrafaelsoares.SpringBootAuth.config.RiskProperties;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.bind.PropertySourcesPlaceholdersResolver;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.UncheckedIOException;

final class RiskPropertiesFixture {

    private RiskPropertiesFixture() {
    }

    static RiskProperties defaults() {
        try {
            MutablePropertySources sources = new MutablePropertySources();
            new YamlPropertySourceLoader().load("application", new ClassPathResource("application.yml"))
                    .forEach(sources::addLast);
            Binder binder = new Binder(
                    ConfigurationPropertySources.from(sources),
                    new PropertySourcesPlaceholdersResolver(sources));
            RiskProperties properties = binder.bind("app.security.risk", RiskProperties.class).get();
            properties.afterPropertiesSet();
            return properties;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

}
