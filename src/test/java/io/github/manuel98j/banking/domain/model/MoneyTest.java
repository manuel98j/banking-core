package io.github.manuel98j.banking.domain.model;

import io.github.manuel98j.banking.domain.exception.CurrencyMismatchException;
import io.github.manuel98j.banking.domain.exception.InvalidAmountException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Currency;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyTest {

    @Test
    void roundsToTwoDecimalsWithBankersRounding() {
        assertThat(Money.euro("2.345").value()).isEqualByComparingTo("2.34");
        assertThat(Money.euro("2.355").value()).isEqualByComparingTo("2.36");
    }

    @Test
    void addsAndSubtracts() {
        Money ten = Money.euro("10.00");
        Money three = Money.euro("3.50");

        assertThat(ten.plus(three)).isEqualTo(Money.euro("13.50"));
        assertThat(ten.minus(three)).isEqualTo(Money.euro("6.50"));
    }

    @Test
    void multipliesByAFactor() {
        assertThat(Money.euro("100.00").times(new BigDecimal("0.0015"))).isEqualTo(Money.euro("0.15"));
    }

    @Test
    void compares() {
        assertThat(Money.euro("5.00").isGreaterThan(Money.euro("4.99"))).isTrue();
        assertThat(Money.euro("5.00").isLessThan(Money.euro("5.00"))).isFalse();
        assertThat(Money.euro("-0.01").isNegative()).isTrue();
        assertThat(Money.zeroEuro().isPositive()).isFalse();
    }

    @Test
    void rejectsOperationsBetweenDifferentCurrencies() {
        Money dollars = Money.of(BigDecimal.ONE, Currency.getInstance("USD"));

        assertThatThrownBy(() -> Money.euro("1.00").plus(dollars))
                .isInstanceOf(CurrencyMismatchException.class);
    }

    @Test
    void rejectsUnparseableAmounts() {
        assertThatThrownBy(() -> Money.euro("ten")).isInstanceOf(InvalidAmountException.class);
        assertThatThrownBy(() -> Money.euro(null)).isInstanceOf(InvalidAmountException.class);
    }

    @Test
    void amountsWithDifferentScaleAreEqual() {
        assertThat(Money.euro("1.5")).isEqualTo(Money.euro("1.50")).hasSameHashCodeAs(Money.euro("1.50"));
    }
}
