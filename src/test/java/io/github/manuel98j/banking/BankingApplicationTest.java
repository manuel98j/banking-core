package io.github.manuel98j.banking;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/** Checks that the Spring context starts with the real configuration. */
@SpringBootTest
class BankingApplicationTest {

    @Test
    void contextLoads() {
        // fails if the bean wiring or the parameters in application.yml are inconsistent
    }
}
