package io.github.manuel98j.banking.domain.rules;

import io.github.manuel98j.banking.domain.model.Iban;
import io.github.manuel98j.banking.domain.model.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class FeeCalculatorTest {

    private final FeeCalculator calculator = new FeeCalculator(
            Money.euro("0.50"), new BigDecimal("0.0015"), Money.euro("5.00"), Money.euro("50.00"));

    /** Syntactically valid IBAN of a country outside the SEPA area (Brazil). */
    private static final Iban NON_SEPA = Iban.of("BR1800360305000010009795493C1");

    @Test
    void flatFeeToSepaCountry() {
        assertThat(calculator.calculate(Iban.of("DE89370400440532013000"), Money.euro("10000.00")))
                .isEqualTo(Money.euro("0.50"));
    }

    @Test
    void percentageToNonSepaCountry() {
        assertThat(calculator.calculate(NON_SEPA, Money.euro("10000.00"))).isEqualTo(Money.euro("15.00"));
    }

    @Test
    void appliesNonSepaMinimum() {
        assertThat(calculator.calculate(NON_SEPA, Money.euro("100.00"))).isEqualTo(Money.euro("5.00"));
    }

    @Test
    void appliesNonSepaMaximum() {
        assertThat(calculator.calculate(NON_SEPA, Money.euro("100000.00"))).isEqualTo(Money.euro("50.00"));
    }
}
