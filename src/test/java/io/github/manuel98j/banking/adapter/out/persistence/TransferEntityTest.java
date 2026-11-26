package io.github.manuel98j.banking.adapter.out.persistence;

import io.github.manuel98j.banking.domain.model.Iban;
import io.github.manuel98j.banking.domain.model.Money;
import io.github.manuel98j.banking.domain.model.Transfer;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Currency;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TransferEntityTest {

    @Test
    void refusesAFeeInAnotherCurrency() {
        LocalDateTime now = LocalDateTime.of(2027, 3, 3, 9, 0);
        Transfer transfer = Transfer.create(Iban.of("IT60X0542811101000000123456"), Iban.of("DE89370400440532013000"),
                Money.euro("100.00"), Money.of(BigDecimal.ONE, Currency.getInstance("USD")), "x",
                now, now.toLocalDate());

        assertThatThrownBy(() -> TransferEntity.from(transfer))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("different currencies");
    }
}
