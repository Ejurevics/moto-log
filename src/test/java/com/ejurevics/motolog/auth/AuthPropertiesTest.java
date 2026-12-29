package com.ejurevics.motolog.auth;

import org.assertj.core.util.Throwables;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.validation.autoconfigure.ValidationAutoConfiguration;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

/** A aplicação não pode subir com o login mal configurado. */
class AuthPropertiesTest {

    private static final String HASH = "$2a$10$" + "a".repeat(53);
    private static final String SECRET = "x".repeat(32);

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ValidationAutoConfiguration.class))
            .withUserConfiguration(Config.class)
            .withPropertyValues("auth.username=teste", "auth.password-hash=" + HASH,
                    "auth.jwt-secret=" + SECRET, "auth.jwt-expiration=12h");

    @Test
    void validConfiguration_starts_andDoesNotLeakSecretsInToString() {
        runner.run(context -> {
            AuthProperties properties = context.getBean(AuthProperties.class);
            assertThat(properties.jwtExpiration()).isEqualTo(Duration.ofHours(12));
            assertThat(properties.toString()).doesNotContain(HASH, SECRET);
        });
    }

    @Test
    void blankUsername_failsToStart() {
        assertFails("auth.username=", "defina AUTH_USERNAME");
    }

    @Test
    void plainTextPassword_failsToStart_withoutShowingItInTheError() {
        assertFails("auth.password-hash=minha-senha", "hash BCrypt completo");
        runner.withPropertyValues("auth.password-hash=minha-senha").run(context ->
                assertThat(Throwables.getStackTrace(context.getStartupFailure())).doesNotContain("minha-senha"));
    }

    @Test
    void truncatedHash_failsToStart() {
        assertFails("auth.password-hash=$2a$10", "hash BCrypt completo");
    }

    @Test
    void shortSecret_failsToStart() {
        assertFails("auth.jwt-secret=" + "x".repeat(31), "pelo menos 32 bytes");
    }

    @Test
    void nonPositiveExpiration_failsToStart() {
        assertFails("auth.jwt-expiration=0s", "maior que zero");
    }

    private void assertFails(String property, String message) {
        runner.withPropertyValues(property).run(context ->
                assertThat(context).getFailure().hasStackTraceContaining(message));
    }

    @Configuration
    @EnableConfigurationProperties(AuthProperties.class)
    static class Config {
    }
}
