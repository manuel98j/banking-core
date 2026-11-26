package io.github.manuel98j.banking.domain.rules;

import io.github.manuel98j.banking.domain.model.Money;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Objects;

/**
 * Credit interest on a current account, as simple interest with the
 * actual/365 day count convention.
 *
 * <p>Withholding tax is applied to gross interest; its rate is a parameter
 * (26% on current account interest in Italy).
 */
public final class InterestCalculator {

    private static final BigDecimal DAYS_PER_YEAR = BigDecimal.valueOf(365);

    private final BigDecimal grossAnnualRate;
    private final BigDecimal withholdingTaxRate;

    public InterestCalculator(BigDecimal grossAnnualRate, BigDecimal withholdingTaxRate) {
        this.grossAnnualRate = Objects.requireNonNull(grossAnnualRate, "grossAnnualRate");
        this.withholdingTaxRate = Objects.requireNonNull(withholdingTaxRate, "withholdingTaxRate");
        if (grossAnnualRate.signum() < 0) {
            throw new IllegalArgumentException("The rate cannot be negative");
        }
        if (withholdingTaxRate.signum() < 0 || withholdingTaxRate.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException("The withholding tax rate must be between 0 and 1");
        }
    }

    /** Gross interest accrued on an average balance over a period of {@code days} days. */
    public Money grossInterest(Money averageBalance, int days) {
        if (days < 0) {
            throw new IllegalArgumentException("The number of days cannot be negative");
        }
        if (!averageBalance.isPositive()) {
            return Money.of(BigDecimal.ZERO, averageBalance.currency());
        }
        BigDecimal factor = grossAnnualRate
                .multiply(BigDecimal.valueOf(days))
                .divide(DAYS_PER_YEAR, MathContext.DECIMAL64);
        return averageBalance.times(factor);
    }

    public Money withholdingTax(Money grossInterest) {
        return grossInterest.times(withholdingTaxRate);
    }

    public Money netInterest(Money averageBalance, int days) {
        Money gross = grossInterest(averageBalance, days);
        return gross.minus(withholdingTax(gross));
    }
}
