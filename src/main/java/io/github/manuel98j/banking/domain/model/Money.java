package io.github.manuel98j.banking.domain.model;

import io.github.manuel98j.banking.domain.exception.CurrencyMismatchException;
import io.github.manuel98j.banking.domain.exception.InvalidAmountException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Objects;

/**
 * Monetary amount with a currency.
 *
 * <p>Amounts are always scaled to two decimal places with
 * {@link RoundingMode#HALF_EVEN}, the banker's rounding that avoids the
 * systematic upward drift of half-up rounding over large volumes of operations.
 */
public final class Money implements Comparable<Money> {

    public static final RoundingMode ROUNDING = RoundingMode.HALF_EVEN;
    public static final int SCALE = 2;

    private static final Currency EURO = Currency.getInstance("EUR");

    private final BigDecimal amount;
    private final Currency currency;

    private Money(BigDecimal amount, Currency currency) {
        this.amount = amount.setScale(SCALE, ROUNDING);
        this.currency = currency;
    }

    public static Money of(BigDecimal amount, Currency currency) {
        if (amount == null || currency == null) {
            throw new InvalidAmountException("Amount and currency are required");
        }
        return new Money(amount, currency);
    }

    public static Money euro(String amount) {
        try {
            return new Money(new BigDecimal(amount), EURO);
        } catch (NumberFormatException | NullPointerException e) {
            throw new InvalidAmountException("Unparseable amount: " + amount);
        }
    }

    public static Money zeroEuro() {
        return new Money(BigDecimal.ZERO, EURO);
    }

    public Money plus(Money other) {
        requireSameCurrency(other);
        return new Money(amount.add(other.amount), currency);
    }

    public Money minus(Money other) {
        requireSameCurrency(other);
        return new Money(amount.subtract(other.amount), currency);
    }

    public Money times(BigDecimal factor) {
        return new Money(amount.multiply(factor), currency);
    }

    public boolean isGreaterThan(Money other) {
        requireSameCurrency(other);
        return amount.compareTo(other.amount) > 0;
    }

    public boolean isLessThan(Money other) {
        requireSameCurrency(other);
        return amount.compareTo(other.amount) < 0;
    }

    public boolean isNegative() {
        return amount.signum() < 0;
    }

    public boolean isPositive() {
        return amount.signum() > 0;
    }

    public BigDecimal value() {
        return amount;
    }

    public Currency currency() {
        return currency;
    }

    private void requireSameCurrency(Money other) {
        if (other == null) {
            throw new InvalidAmountException("Missing operand");
        }
        if (!currency.equals(other.currency)) {
            throw new CurrencyMismatchException(
                    "Different currencies: " + currency.getCurrencyCode() + " and " + other.currency.getCurrencyCode());
        }
    }

    @Override
    public int compareTo(Money other) {
        requireSameCurrency(other);
        return amount.compareTo(other.amount);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Money money)) {
            return false;
        }
        return amount.compareTo(money.amount) == 0 && currency.equals(money.currency);
    }

    @Override
    public int hashCode() {
        return Objects.hash(amount.stripTrailingZeros(), currency);
    }

    @Override
    public String toString() {
        return amount.toPlainString() + " " + currency.getCurrencyCode();
    }
}
