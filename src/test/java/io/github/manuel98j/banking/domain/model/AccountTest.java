package io.github.manuel98j.banking.domain.model;

import io.github.manuel98j.banking.domain.exception.AccountInactiveException;
import io.github.manuel98j.banking.domain.exception.InsufficientFundsException;
import io.github.manuel98j.banking.domain.exception.InvalidAmountException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AccountTest {

    private static Account account(String balance) {
        return new Account(Iban.of("IT60X0542811101000000123456"), "John Smith", Money.euro(balance));
    }

    @Test
    void debitsAndCredits() {
        Account account = account("100.00");

        account.debit(Money.euro("30.00"));
        account.credit(Money.euro("5.00"));

        assertThat(account.balance()).isEqualTo(Money.euro("75.00"));
    }

    @Test
    void rejectsDebitAboveBalance() {
        assertThatThrownBy(() -> account("100.00").debit(Money.euro("100.01")))
                .isInstanceOf(InsufficientFundsException.class);
    }

    @Test
    void rejectsOperationsOnBlockedAccount() {
        Account account = account("100.00");
        account.block();

        assertThatThrownBy(() -> account.credit(Money.euro("1.00")))
                .isInstanceOf(AccountInactiveException.class);
    }

    @Test
    void rejectsNonPositiveAmounts() {
        assertThatThrownBy(() -> account("100.00").credit(Money.euro("-1.00")))
                .isInstanceOf(InvalidAmountException.class);
    }

    @Test
    void rejectsNegativeInitialBalance() {
        assertThatThrownBy(() -> account("-1.00")).isInstanceOf(InvalidAmountException.class);
    }

    @Test
    void aNewAccountIsActiveAndHasNoVersion() {
        Account account = account("1.00");

        assertThat(account.isActive()).isTrue();
        assertThat(account.version()).isNull();
    }

    @Test
    void restoresTheStoredState() {
        Account account = Account.restore(Iban.of("IT60X0542811101000000123456"), "John Smith",
                Money.euro("42.00"), false, 7);

        assertThat(account.holder()).isEqualTo("John Smith");
        assertThat(account.balance()).isEqualTo(Money.euro("42.00"));
        assertThat(account.isActive()).isFalse();
        assertThat(account.version()).isEqualTo(7L);
    }
}
