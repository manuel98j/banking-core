package io.github.manuel98j.banking.domain.rules;

import io.github.manuel98j.banking.domain.model.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/** Rule R10 and requirement RF10: simple interest, actual/365, net of a 26% withholding tax. */
class InterestCalculatorTest {

    private final InterestCalculator calculator =
            new InterestCalculator(new BigDecimal("0.01"), new BigDecimal("0.26"));

    @Test
    void netInterestIsTheGrossInterestLessTheWithholdingTax() {
        // 10,000 € at 1% for one year: 100 € gross, 26 € withheld
        assertThat(calculator.netInterest(Money.euro("10000.00"), 365)).isEqualTo(Money.euro("74.00"));
    }
}
