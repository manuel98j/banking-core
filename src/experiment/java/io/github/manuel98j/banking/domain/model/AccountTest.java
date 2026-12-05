package io.github.manuel98j.banking.domain.model;

import io.github.manuel98j.banking.domain.exception.AccountInactiveException;
import io.github.manuel98j.banking.domain.exception.InsufficientFundsException;
import io.github.manuel98j.banking.domain.exception.InvalidAmountException;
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
                .isInstanceOf(InsufficientFundsException.class)
                .hasMessageContaining("IT60X0542811101000000123456")
                .hasMessageContaining("1500.00 EUR");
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

    // Added to complete line and branch coverage (step 2 of the method)

    @Test
    void anAccountCannotBeOpenedWithANegativeBalance() {
        assertThatThrownBy(() -> new Account(IBAN, "Mario Rossi", Money.euro("-100.00")))
                .isInstanceOf(InvalidAmountException.class);
    }

    @Test
    void aStoredAccountIsRestoredWithItsState() {
        Account restored = Account.restore(IBAN, "Mario Rossi", Money.euro("500.00"), false, 3);

        assertThat(restored.holder()).isEqualTo("Mario Rossi");
        assertThat(restored.balance()).isEqualTo(Money.euro("500.00"));
        assertThat(restored.isActive()).isFalse();
        assertThat(restored.version()).isEqualTo(3L);
    }

    @Test
    void aDebitOfANegativeAmountIsRefused() {
        assertThatThrownBy(() -> account.debit(Money.euro("-250.00")))
                .isInstanceOf(InvalidAmountException.class);
    }

    @Test
    void aDebitWithoutAnAmountIsRefused() {
        assertThatThrownBy(() -> account.debit(null))
                .isInstanceOf(InvalidAmountException.class);
    }

    // Added in the revision (step 4 of the method)

    @Test
    void aCreditOfANegativeAmountIsRefused() {
        assertThatThrownBy(() -> account.credit(Money.euro("-250.00")))
                .isInstanceOf(InvalidAmountException.class);
    }
}
