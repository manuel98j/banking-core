package io.github.manuel98j.banking.domain.rules;

import io.github.manuel98j.banking.domain.exception.LimitExceededException;
import io.github.manuel98j.banking.domain.model.Money;
import org.junit.jupiter.api.Test;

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
}
