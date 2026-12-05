package io.github.manuel98j.banking.domain.model;

import io.github.manuel98j.banking.domain.exception.CurrencyMismatchException;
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
}
