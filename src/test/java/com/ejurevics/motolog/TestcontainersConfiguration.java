package com.ejurevics.motolog;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * PostgreSQL descartável para os testes que sobem a aplicação inteira (ADR 0003).
 * {@code @ServiceConnection} faz o Spring Boot apontar o DataSource para o container,
 * ignorando as variáveis DB_URL/DB_USERNAME/DB_PASSWORD.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer("postgres:18-alpine");
    }
}
