package io.github.manuel98j.banking.domain.rules;

import io.github.manuel98j.banking.domain.model.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InterestCalculatorTest {

    private final InterestCalculator calculator =
            new InterestCalculator(new BigDecimal("0.02"), new BigDecimal("0.26"));

    @Test
    void grossInterestOverOneYear() {
        assertThat(calculator.grossInterest(Money.euro("10000.00"), 365)).isEqualTo(Money.euro("200.00"));
    }

    @Test
    void netInterestAfterWithholdingTax() {
        assertThat(calculator.netInterest(Money.euro("10000.00"), 365)).isEqualTo(Money.euro("148.00"));
    }

    @Test
    void noInterestOnZeroBalance() {
        assertThat(calculator.grossInterest(Money.zeroEuro(), 365)).isEqualTo(Money.zeroEuro());
    }

    @Test
    void rejectsNegativeDays() {
        assertThatThrownBy(() -> calculator.grossInterest(Money.euro("100.00"), -1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
