package io.github.manuel98j.banking.domain.rules;

import io.github.manuel98j.banking.domain.exception.LimitExceededException;
import io.github.manuel98j.banking.domain.model.Money;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Rule R6: per-transaction limit of 15,000 € and daily limit of 30,000 €. */
class LimitPolicyTest {

    private final LimitPolicy limits = new LimitPolicy(Money.euro("15000.00"), Money.euro("30000.00"));

    @Test
    void anAmountWithinBothLimitsIsAllowed() {
        assertThatCode(() -> limits.check(Money.euro("1000.00"), Money.euro("5000.00")))
                .doesNotThrowAnyException();
    }

    @Test
    void anAmountAboveThePerTransactionLimitIsRefused() {
        assertThatThrownBy(() -> limits.check(Money.euro("20000.00"), Money.zeroEuro()))
                .isInstanceOf(LimitExceededException.class);
    }

    @Test
    void anAmountThatTakesTheDayAboveTheDailyLimitIsRefused() {
        assertThatThrownBy(() -> limits.check(Money.euro("10000.00"), Money.euro("25000.00")))
                .isInstanceOf(LimitExceededException.class);
    }

    // Added to complete line and branch coverage (step 2 of the method)

    @Test
    void aPerTransactionLimitAboveTheDailyLimitIsRefused() {
        assertThatThrownBy(() -> new LimitPolicy(Money.euro("40000.00"), Money.euro("30000.00")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void exposesTheConfiguredLimits() {
        assertThat(limits.perTransactionLimit()).isEqualTo(Money.euro("15000.00"));
        assertThat(limits.dailyLimit()).isEqualTo(Money.euro("30000.00"));
    }

    // Added in the revision (step 4 of the method)

    @Test
    void anAmountEqualToThePerTransactionLimitIsAllowed() {
        assertThatCode(() -> limits.check(Money.euro("15000.00"), Money.zeroEuro()))
                .doesNotThrowAnyException();
    }
}
