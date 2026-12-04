package io.github.manuel98j.banking.application.service;

import io.github.manuel98j.banking.adapter.out.memory.InMemoryAccountRepository;
import io.github.manuel98j.banking.domain.exception.AccountNotFoundException;
import io.github.manuel98j.banking.domain.model.Account;
import io.github.manuel98j.banking.domain.model.Iban;
import io.github.manuel98j.banking.domain.model.Money;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AccountBlockingServiceTest {

    private static final String IBAN = "IT60X0542811101000000123456";

    private final InMemoryAccountRepository accounts = new InMemoryAccountRepository();
    private final AccountBlockingService service = new AccountBlockingService(accounts);

    @Test
    void blocksAndUnblocksAnAccount() {
        accounts.save(new Account(Iban.of(IBAN), "John Smith", Money.euro("10.00")));

        assertThat(service.block(IBAN).isActive()).isFalse();
        assertThat(accounts.findByIban(Iban.of(IBAN)).orElseThrow().isActive()).isFalse();

        assertThat(service.unblock(IBAN).isActive()).isTrue();
        assertThat(accounts.findByIban(Iban.of(IBAN)).orElseThrow().isActive()).isTrue();
    }

    @Test
    void anUnknownAccountIsNotFound() {
        assertThatThrownBy(() -> service.block(IBAN)).isInstanceOf(AccountNotFoundException.class);
    }
}
