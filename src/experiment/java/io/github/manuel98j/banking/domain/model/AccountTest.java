package io.github.manuel98j.banking.domain.model;

import io.github.manuel98j.banking.domain.exception.AccountInactiveException;
import io.github.manuel98j.banking.domain.exception.InsufficientFundsException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Rules R4 (no overdraft) and R5 (blocked account), requirement RF9 (block and unblock). */
class AccountTest {

    private static final Iban IBAN = Iban.of("IT60X0542811101000000123456");

    private final Account account = new Account(IBAN, "Mario Rossi", Money.euro("1000.00"));

    @Test
    void aDebitReducesTheBalance() {
        account.debit(Money.euro("250.00"));

        assertThat(account.balance()).isEqualTo(Money.euro("750.00"));
    }

    @Test
    void aDebitAboveTheBalanceIsRefused() {
        assertThatThrownBy(() -> account.debit(Money.euro("1500.00")))
                .isInstanceOf(InsufficientFundsException.class);
    }

    @Test
    void aBlockedAccountCannotBeDebited() {
        account.block();

        assertThatThrownBy(() -> account.debit(Money.euro("250.00")))
                .isInstanceOf(AccountInactiveException.class);
    }

    @Test
    void aBlockedAccountCannotBeCredited() {
        account.block();

        assertThatThrownBy(() -> account.credit(Money.euro("250.00")))
                .isInstanceOf(AccountInactiveException.class);
    }

    @Test
    void anAccountCanBeBlocked() {
        account.block();

        assertThat(account.isActive()).isFalse();
    }

    @Test
    void aBlockedAccountCanBeUnblocked() {
        account.block();
        account.unblock();

        assertThat(account.isActive()).isTrue();
    }
}
