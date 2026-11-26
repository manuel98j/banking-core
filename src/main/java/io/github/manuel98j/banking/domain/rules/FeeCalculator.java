package io.github.manuel98j.banking.domain.rules;

import io.github.manuel98j.banking.domain.model.Iban;
import io.github.manuel98j.banking.domain.model.Money;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Set;

/**
 * Fees on outgoing transfers.
 *
 * <p>Transfers to a SEPA country pay a flat fee; transfers to other countries pay
 * a percentage of the amount, bounded by a minimum and a maximum. The values are
 * configurable parameters of the case study.
 */
public final class FeeCalculator {

    /**
     * Countries in the SEPA scheme: European Union, EEA, Switzerland, United Kingdom,
     * Monaco, San Marino, Andorra and Vatican City. The list must be kept in line
     * with the one published by the European Payments Council.
     */
    public static final Set<String> SEPA_COUNTRIES = Set.of(
            "AT", "BE", "BG", "HR", "CY", "CZ", "DK", "EE", "FI", "FR", "DE", "GR", "HU", "IE",
            "IT", "LV", "LT", "LU", "MT", "NL", "PL", "PT", "RO", "SK", "SI", "ES", "SE",
            "IS", "LI", "NO",
            "CH", "GB", "MC", "SM", "AD", "VA");

    private final Money sepaFee;
    private final BigDecimal nonSepaRate;
    private final Money nonSepaMinimum;
    private final Money nonSepaMaximum;

    public FeeCalculator(Money sepaFee, BigDecimal nonSepaRate, Money nonSepaMinimum, Money nonSepaMaximum) {
        this.sepaFee = Objects.requireNonNull(sepaFee, "sepaFee");
        this.nonSepaRate = Objects.requireNonNull(nonSepaRate, "nonSepaRate");
        this.nonSepaMinimum = Objects.requireNonNull(nonSepaMinimum, "nonSepaMinimum");
        this.nonSepaMaximum = Objects.requireNonNull(nonSepaMaximum, "nonSepaMaximum");
        if (nonSepaMinimum.isGreaterThan(nonSepaMaximum)) {
            throw new IllegalArgumentException("The non-SEPA minimum exceeds the maximum");
        }
    }

    public Money calculate(Iban creditor, Money amount) {
        if (SEPA_COUNTRIES.contains(creditor.countryCode())) {
            return sepaFee;
        }
        Money percentageFee = amount.times(nonSepaRate);
        if (percentageFee.isLessThan(nonSepaMinimum)) {
            return nonSepaMinimum;
        }
        if (percentageFee.isGreaterThan(nonSepaMaximum)) {
            return nonSepaMaximum;
        }
        return percentageFee;
    }
}
