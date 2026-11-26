package io.github.manuel98j.banking;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * PostgreSQL in a Docker container, used by the integration tests and by the local
 * run ({@link TestBankingApplication}). Spring Boot reads the connection details
 * from the container, so no database settings are needed.
 */
@TestConfiguration(proxyBeanMethods = false)
public class PostgresContainerConfiguration {

    static final String IMAGE = "postgres:17-alpine";

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer(IMAGE);
    }
}
