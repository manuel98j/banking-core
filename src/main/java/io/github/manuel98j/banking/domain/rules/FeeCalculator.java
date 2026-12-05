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
     * IBAN country codes in the geographical scope of the SEPA schemes, from the list
     * published by the European Payments Council (EPC409-09, version 8.0, December
     * 2025): the 27 EU member states, the 3 other EEA countries, the 11 non-EEA
     * countries (Albania, Andorra, Moldova, Monaco, Montenegro, North Macedonia,
     * San Marino, Serbia, Switzerland, United Kingdom, Vatican City) and Gibraltar,
     * the only territory with an IBAN code of its own. The other territories in the
     * scope use the IBAN code of their country (Jersey, for example, uses GB). The
     * list must be kept in line with the one published by the EPC.
     */
    public static final Set<String> SEPA_COUNTRIES = Set.of(
            "AT", "BE", "BG", "HR", "CY", "CZ", "DK", "EE", "FI", "FR", "DE", "GR", "HU", "IE",
            "IT", "LV", "LT", "LU", "MT", "NL", "PL", "PT", "RO", "SK", "SI", "ES", "SE",
            "IS", "LI", "NO",
            "AL", "AD", "MD", "MC", "ME", "MK", "SM", "RS", "CH", "GB", "VA",
            "GI");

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
