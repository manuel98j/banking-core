package io.github.manuel98j.banking.domain.model;

import io.github.manuel98j.banking.domain.exception.CurrencyMismatchException;
import io.github.manuel98j.banking.domain.exception.InvalidAmountException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Currency;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Rule R2: two decimals, HALF_EVEN rounding, operations within one currency. */
class MoneyTest {

    private static final Currency USD = Currency.getInstance("USD");

    @Test
    void keepsTwoDecimalsWithHalfEvenRounding() {
        assertThat(Money.euro("12.345").value()).isEqualTo(new BigDecimal("12.34"));
    }

    @Test
    void doesNotAddAmountsInDifferentCurrencies() {
        Money euro = Money.euro("100.00");
        Money dollars = Money.of(new BigDecimal("100.00"), USD);

        assertThatThrownBy(() -> euro.plus(dollars)).isInstanceOf(CurrencyMismatchException.class);
    }

    // Added to complete line and branch coverage (step 2 of the method)

    @Test
    void amountAndCurrencyAreRequired() {
        assertThatThrownBy(() -> Money.of(null, USD)).isInstanceOf(InvalidAmountException.class);
        assertThatThrownBy(() -> Money.of(new BigDecimal("100.00"), null)).isInstanceOf(InvalidAmountException.class);
    }

    @Test
    void anUnparseableAmountIsRefused() {
        assertThatThrownBy(() -> Money.euro("one hundred")).isInstanceOf(InvalidAmountException.class);
    }

    @Test
    void keepsItsCurrency() {
        assertThat(Money.of(new BigDecimal("100.00"), USD).currency()).isEqualTo(USD);
    }

    @Test
    void anOperationNeedsASecondAmount() {
        assertThatThrownBy(() -> Money.euro("100.00").plus(null)).isInstanceOf(InvalidAmountException.class);
    }

    @Test
    void comparesAmounts() {
        assertThat(Money.euro("100.00").compareTo(Money.euro("50.00"))).isPositive();
    }

    @Test
    void amountsWithTheSameValueAndCurrencyAreEqual() {
        Money money = Money.euro("100.5");

        assertThat(money.equals(money)).isTrue();
        assertThat(money).isEqualTo(Money.euro("100.50")).hasSameHashCodeAs(Money.euro("100.50"));
    }

    @Test
    void amountsWithADifferentValueOrCurrencyAreNotEqual() {
        Money money = Money.euro("100.00");

        assertThat(money).isNotEqualTo(Money.euro("200.00"));
        assertThat(money).isNotEqualTo(Money.of(new BigDecimal("100.00"), USD));
        assertThat(money).isNotEqualTo("100.00 EUR");
    }

    // Added in the revision (step 4 of the method)

    @Test
    void anAmountIsNotLessThanAnEqualOne() {
        assertThat(Money.euro("5.00").isLessThan(Money.euro("5.00"))).isFalse();
    }

    @Test
    void comparisonsAndSubtractionsDoNotMixCurrencies() {
        Money euro = Money.euro("100.00");
        Money dollars = Money.of(new BigDecimal("100.00"), USD);

        assertThatThrownBy(() -> euro.minus(dollars)).isInstanceOf(CurrencyMismatchException.class);
        assertThatThrownBy(() -> euro.isGreaterThan(dollars)).isInstanceOf(CurrencyMismatchException.class);
        assertThatThrownBy(() -> euro.isLessThan(dollars)).isInstanceOf(CurrencyMismatchException.class);
        assertThatThrownBy(() -> euro.compareTo(dollars)).isInstanceOf(CurrencyMismatchException.class);
    }
}
