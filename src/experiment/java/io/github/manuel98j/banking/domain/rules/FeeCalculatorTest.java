package io.github.manuel98j.banking.domain.rules;

import io.github.manuel98j.banking.domain.model.Iban;
import io.github.manuel98j.banking.domain.model.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Rule R7: flat fee towards SEPA countries, percentage with minimum and maximum elsewhere. */
class FeeCalculatorTest {

    private static final Iban GERMAN = Iban.of("DE89370400440532013000");
    /** Brazil is outside the SEPA scope. */
    private static final Iban BRAZILIAN = Iban.of("BR1800360305000010009795493C1");

    private final FeeCalculator calculator = new FeeCalculator(
            Money.euro("0.50"), new BigDecimal("0.0015"), Money.euro("5.00"), Money.euro("50.00"));

    @Test
    void aTransferToASepaCountryPaysTheFlatFee() {
        assertThat(calculator.calculate(GERMAN, Money.euro("1000.00"))).isEqualTo(Money.euro("0.50"));
    }

    @Test
    void aTransferOutsideSepaPaysThePercentage() {
        assertThat(calculator.calculate(BRAZILIAN, Money.euro("10000.00"))).isEqualTo(Money.euro("15.00"));
    }

    @Test
    void aSmallTransferOutsideSepaPaysTheMinimum() {
        assertThat(calculator.calculate(BRAZILIAN, Money.euro("1000.00"))).isEqualTo(Money.euro("5.00"));
    }

    @Test
    void aLargeTransferOutsideSepaPaysTheMaximum() {
        assertThat(calculator.calculate(BRAZILIAN, Money.euro("50000.00"))).isEqualTo(Money.euro("50.00"));
    }

    // Added to complete line and branch coverage (step 2 of the method)

    @Test
    void aMinimumAboveTheMaximumIsRefused() {
        assertThatThrownBy(() -> new FeeCalculator(
                Money.euro("0.50"), new BigDecimal("0.0015"), Money.euro("60.00"), Money.euro("50.00")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
