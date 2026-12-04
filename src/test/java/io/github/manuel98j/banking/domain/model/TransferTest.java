package io.github.manuel98j.banking.domain.model;

import io.github.manuel98j.banking.domain.exception.IllegalTransitionException;
import io.github.manuel98j.banking.domain.exception.InvalidAmountException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TransferTest {

    private static final Iban DEBTOR = Iban.of("IT60X0542811101000000123456");
    private static final Iban CREDITOR = Iban.of("DE89370400440532013000");
    private static final LocalDateTime NOW = LocalDateTime.of(2027, 3, 1, 10, 0);
    private static final LocalDate TODAY = NOW.toLocalDate();

    private static Transfer transfer(String amount, String remittanceInfo) {
        return Transfer.create(DEBTOR, CREDITOR, Money.euro(amount), Money.euro("0.50"),
                remittanceInfo, NOW, TODAY);
    }

    @Test
    void startsCreatedAndGoesThroughItsLifeCycle() {
        Transfer transfer = transfer("100.00", "March rent");
        assertThat(transfer.status()).isEqualTo(TransferStatus.CREATED);

        transfer.authorize();
        transfer.execute();

        assertThat(transfer.status()).isEqualTo(TransferStatus.EXECUTED);
    }

    @Test
    void totalDebitIncludesTheFee() {
        assertThat(transfer("100.00", "x").totalDebit()).isEqualTo(Money.euro("100.50"));
    }

    @Test
    void rejectionKeepsTheReason() {
        Transfer transfer = transfer("100.00", "x");

        transfer.reject("Creditor unreachable");

        assertThat(transfer.status()).isEqualTo(TransferStatus.REJECTED);
        assertThat(transfer.rejectionReason()).isEqualTo("Creditor unreachable");
        assertThat(transfer.countsTowardsDailyLimit()).isFalse();
    }

    @Test
    void anExecutedTransferCannotBeCancelled() {
        Transfer transfer = transfer("100.00", "x");
        transfer.authorize();
        transfer.execute();

        assertThatThrownBy(transfer::cancel).isInstanceOf(IllegalTransitionException.class);
    }

    @Test
    void rejectsNonPositiveAmount() {
        assertThatThrownBy(() -> transfer("0.00", "x")).isInstanceOf(InvalidAmountException.class);
    }

    @Test
    void rejectsDebtorEqualToCreditor() {
        assertThatThrownBy(() -> Transfer.create(DEBTOR, DEBTOR, Money.euro("1.00"),
                Money.euro("0.50"), "x", NOW, TODAY))
                .isInstanceOf(InvalidAmountException.class);
    }

    @Test
    void rejectsTooLongRemittanceInfo() {
        assertThatThrownBy(() -> transfer("1.00", "a".repeat(Transfer.MAX_REMITTANCE_INFO_LENGTH + 1)))
                .isInstanceOf(InvalidAmountException.class);
    }

    @Test
    void rejectsExecutionDateInThePast() {
        assertThatThrownBy(() -> Transfer.create(DEBTOR, CREDITOR, Money.euro("1.00"),
                Money.euro("0.50"), "x", NOW, TODAY.minusDays(1)))
                .isInstanceOf(InvalidAmountException.class);
    }

    @Test
    void anAuthorizedTransferIsDueFromItsExecutionDateOn() {
        Transfer transfer = Transfer.create(DEBTOR, CREDITOR, Money.euro("1.00"), Money.euro("0.50"),
                "x", NOW, TODAY.plusDays(2));
        transfer.authorize();

        assertThat(transfer.isDueOn(TODAY.plusDays(1))).isFalse();
        assertThat(transfer.isDueOn(TODAY.plusDays(2))).isTrue();
        assertThat(transfer.isDueOn(TODAY.plusDays(3))).isTrue();
    }

    @Test
    void onlyAnAuthorizedTransferIsDue() {
        Transfer created = transfer("1.00", "x");
        Transfer executed = transfer("1.00", "x");
        executed.authorize();
        executed.execute();

        assertThat(created.isDueOn(TODAY)).isFalse();
        assertThat(executed.isDueOn(TODAY)).isFalse();
    }

    @Test
    void aNewTransferHasNoVersion() {
        assertThat(transfer("1.00", "x").version()).isNull();
    }

    @Test
    void restoresTheStoredStateAndContinuesItsLifeCycle() {
        UUID id = UUID.randomUUID();
        Transfer transfer = Transfer.restore(id, DEBTOR, CREDITOR, Money.euro("10.00"), Money.euro("0.50"),
                "Invoice 7", NOW, TODAY, TransferStatus.AUTHORIZED, null, 3);

        assertThat(transfer.id()).isEqualTo(id);
        assertThat(transfer.remittanceInfo()).isEqualTo("Invoice 7");
        assertThat(transfer.status()).isEqualTo(TransferStatus.AUTHORIZED);
        assertThat(transfer.version()).isEqualTo(3L);

        transfer.execute();

        assertThat(transfer.status()).isEqualTo(TransferStatus.EXECUTED);
    }
}
