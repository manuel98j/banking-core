package io.github.manuel98j.banking.domain.rules;

import io.github.manuel98j.banking.domain.model.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Rule R10 and requirement RF10: simple interest, actual/365, net of a 26% withholding tax. */
class InterestCalculatorTest {

    private final InterestCalculator calculator =
            new InterestCalculator(new BigDecimal("0.01"), new BigDecimal("0.26"));

    @Test
    void netInterestIsTheGrossInterestLessTheWithholdingTax() {
        // 10,000 € at 1% for one year: 100 € gross, 26 € withheld
        assertThat(calculator.netInterest(Money.euro("10000.00"), 365)).isEqualTo(Money.euro("74.00"));
    }

    // Added to complete line and branch coverage (step 2 of the method)

    @Test
    void aNegativeRateIsRefused() {
        assertThatThrownBy(() -> new InterestCalculator(new BigDecimal("-0.01"), new BigDecimal("0.26")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aNegativeWithholdingTaxRateIsRefused() {
        assertThatThrownBy(() -> new InterestCalculator(new BigDecimal("0.01"), new BigDecimal("-0.26")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aWithholdingTaxRateAboveOneIsRefused() {
        // 26 instead of 0.26: the rate is a fraction, not a percentage
        assertThatThrownBy(() -> new InterestCalculator(new BigDecimal("0.01"), new BigDecimal("26")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aNegativeNumberOfDaysIsRefused() {
        assertThatThrownBy(() -> calculator.grossInterest(Money.euro("10000.00"), -30))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void anEmptyAccountEarnsNoInterest() {
        assertThat(calculator.grossInterest(Money.zeroEuro(), 365)).isEqualTo(Money.zeroEuro());
    }

    // Added in the revision (step 4 of the method)

    @Test
    void aZeroRateIsAllowedAndEarnsNothing() {
        InterestCalculator noInterest = new InterestCalculator(BigDecimal.ZERO, new BigDecimal("0.26"));

        assertThat(noInterest.grossInterest(Money.euro("10000.00"), 365)).isEqualTo(Money.zeroEuro());
    }

    @Test
    void withoutWithholdingTaxTheNetInterestIsTheGrossInterest() {
        InterestCalculator taxFree = new InterestCalculator(new BigDecimal("0.01"), BigDecimal.ZERO);

        assertThat(taxFree.netInterest(Money.euro("10000.00"), 365)).isEqualTo(Money.euro("100.00"));
    }

    @Test
    void aWithholdingTaxRateOfOneLeavesNoNetInterest() {
        InterestCalculator fullyTaxed = new InterestCalculator(new BigDecimal("0.01"), BigDecimal.ONE);

        assertThat(fullyTaxed.netInterest(Money.euro("10000.00"), 365)).isEqualTo(Money.zeroEuro());
    }

    @Test
    void zeroDaysEarnNoInterest() {
        assertThat(calculator.grossInterest(Money.euro("10000.00"), 0)).isEqualTo(Money.zeroEuro());
    }
}
