package io.github.manuel98j.banking;

import org.springframework.boot.SpringApplication;

/**
 * Starts the application locally against PostgreSQL in a container, with two demo
 * accounts: {@code mvn spring-boot:test-run}. Docker must be running.
 */
public class TestBankingApplication {

    public static void main(String[] args) {
        SpringApplication.from(BankingApplication::main)
                .with(PostgresContainerConfiguration.class, DemoAccountsConfiguration.class)
                .run(args);
    }
}
