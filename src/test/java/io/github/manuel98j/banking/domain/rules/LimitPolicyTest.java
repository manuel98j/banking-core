package io.github.manuel98j.banking.domain.rules;

import io.github.manuel98j.banking.domain.exception.LimitExceededException;
import io.github.manuel98j.banking.domain.model.Money;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LimitPolicyTest {

    private final LimitPolicy limits = new LimitPolicy(Money.euro("1000.00"), Money.euro("2000.00"));

    @Test
    void allowsAmountBelowTheLimits() {
        assertThatCode(() -> limits.check(Money.euro("500.00"), Money.zeroEuro()))
                .doesNotThrowAnyException();
    }

    @Test
    void rejectsAmountAboveThePerTransactionLimit() {
        assertThatThrownBy(() -> limits.check(Money.euro("1500.00"), Money.zeroEuro()))
                .isInstanceOf(LimitExceededException.class);
    }

    @Test
    void rejectsExceedingTheDailyLimit() {
        assertThatThrownBy(() -> limits.check(Money.euro("900.00"), Money.euro("1500.00")))
                .isInstanceOf(LimitExceededException.class);
    }

    @Test
    void rejectsInconsistentConfiguration() {
        assertThatThrownBy(() -> new LimitPolicy(Money.euro("3000.00"), Money.euro("2000.00")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
