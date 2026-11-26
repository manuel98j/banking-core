package io.github.manuel98j.banking;

import io.github.manuel98j.banking.application.port.out.AccountRepository;
import io.github.manuel98j.banking.domain.model.Account;
import io.github.manuel98j.banking.domain.model.Iban;
import io.github.manuel98j.banking.domain.model.Money;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * Demo accounts for the local run, with the sample IBANs published in the
 * standards: no real data.
 */
@TestConfiguration(proxyBeanMethods = false)
class DemoAccountsConfiguration {

    @Bean
    ApplicationRunner demoAccounts(AccountRepository accounts) {
        return args -> {
            saveIfMissing(accounts, new Account(
                    Iban.of("IT60X0542811101000000123456"), "Demo account A", Money.euro("10000.00")));
            saveIfMissing(accounts, new Account(
                    Iban.of("DE89370400440532013000"), "Demo account B", Money.euro("2500.00")));
        };
    }

    private static void saveIfMissing(AccountRepository accounts, Account account) {
        if (accounts.findByIban(account.iban()).isEmpty()) {
            accounts.save(account);
        }
    }
}
