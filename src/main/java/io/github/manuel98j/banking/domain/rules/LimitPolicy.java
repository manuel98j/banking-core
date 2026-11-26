package io.github.manuel98j.banking.domain.rules;

import io.github.manuel98j.banking.domain.exception.LimitExceededException;
import io.github.manuel98j.banking.domain.model.Money;

import java.util.Objects;

/**
 * Amount limits on outgoing transfers.
 *
 * <p>The values are configurable parameters defined for the case study, not the
 * rules of a real bank. An amount equal to the limit is allowed.
 */
public final class LimitPolicy {

    private final Money perTransactionLimit;
    private final Money dailyLimit;

    public LimitPolicy(Money perTransactionLimit, Money dailyLimit) {
        this.perTransactionLimit = Objects.requireNonNull(perTransactionLimit, "perTransactionLimit");
        this.dailyLimit = Objects.requireNonNull(dailyLimit, "dailyLimit");
        if (perTransactionLimit.isGreaterThan(dailyLimit)) {
            throw new IllegalArgumentException("The per-transaction limit exceeds the daily limit");
        }
    }

    /**
     * Checks that a new transfer complies with both limits.
     *
     * @param amount                 amount of the transfer to submit
     * @param alreadySubmittedToday  sum of the transfers already submitted on the same day
     */
    public void check(Money amount, Money alreadySubmittedToday) {
        if (amount.isGreaterThan(perTransactionLimit)) {
            throw new LimitExceededException(
                    "Amount " + amount + " exceeds the per-transaction limit of " + perTransactionLimit);
        }
        Money dailyTotal = alreadySubmittedToday.plus(amount);
        if (dailyTotal.isGreaterThan(dailyLimit)) {
            throw new LimitExceededException(
                    "Daily total " + dailyTotal + " exceeds the limit of " + dailyLimit);
        }
    }

    public Money perTransactionLimit() {
        return perTransactionLimit;
    }

    public Money dailyLimit() {
        return dailyLimit;
    }
}
