package io.github.manuel98j.banking.domain.model;

import io.github.manuel98j.banking.domain.exception.IllegalTransitionException;
import io.github.manuel98j.banking.domain.exception.InvalidAmountException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Rule R3 (valid transfer), requirement RF5 (amount and fee debited), rule R6
 * (transfers counted towards the daily limit) and rule R11 (life cycle).
 */
class TransferTest {

    private static final Iban DEBTOR = Iban.of("IT60X0542811101000000123456");
    private static final Iban CREDITOR = Iban.of("DE89370400440532013000");
    private static final LocalDateTime NOW = LocalDateTime.of(2027, 3, 2, 10, 0);
    private static final LocalDate TODAY = NOW.toLocalDate();
    private static final Money AMOUNT = Money.euro("1000.00");
    private static final Money FEE = Money.euro("0.50");

    private static Transfer transfer() {
        return Transfer.create(DEBTOR, CREDITOR, AMOUNT, FEE, "March rent", NOW, TODAY);
    }

    // R3

    @Test
    void aValidTransferIsCreated() {
        assertThat(transfer().status()).isEqualTo(TransferStatus.CREATED);
    }

    @Test
    void theAmountMustBePositive() {
        assertThatThrownBy(() -> Transfer.create(DEBTOR, CREDITOR, Money.euro("-100.00"), FEE, "March rent", NOW, TODAY))
                .isInstanceOf(InvalidAmountException.class);
    }

    @Test
    void theFeeCannotBeNegative() {
        assertThatThrownBy(() -> Transfer.create(DEBTOR, CREDITOR, AMOUNT, Money.euro("-0.50"), "March rent", NOW, TODAY))
                .isInstanceOf(InvalidAmountException.class);
    }

    @Test
    void debtorAndCreditorMustBeDifferentAccounts() {
        assertThatThrownBy(() -> Transfer.create(DEBTOR, DEBTOR, AMOUNT, FEE, "March rent", NOW, TODAY))
                .isInstanceOf(InvalidAmountException.class);
    }

    @Test
    void theRemittanceInformationCannotExceed140Characters() {
        String remittanceInfo = "x".repeat(200);

        assertThatThrownBy(() -> Transfer.create(DEBTOR, CREDITOR, AMOUNT, FEE, remittanceInfo, NOW, TODAY))
                .isInstanceOf(InvalidAmountException.class);
    }

    @Test
    void theExecutionDateCannotPrecedeTheCreation() {
        LocalDate lastWeek = TODAY.minusWeeks(1);

        assertThatThrownBy(() -> Transfer.create(DEBTOR, CREDITOR, AMOUNT, FEE, "March rent", NOW, lastWeek))
                .isInstanceOf(InvalidAmountException.class);
    }

    // RF5

    @Test
    void theTotalDebitIsTheAmountPlusTheFee() {
        assertThat(transfer().totalDebit()).isEqualTo(Money.euro("1000.50"));
    }

    // R6

    @Test
    void anAuthorizedTransferCountsTowardsTheDailyLimit() {
        Transfer transfer = transfer();
        transfer.authorize();

        assertThat(transfer.countsTowardsDailyLimit()).isTrue();
    }

    @Test
    void aRejectedTransferDoesNotCountTowardsTheDailyLimit() {
        Transfer transfer = transfer();
        transfer.authorize();
        transfer.reject("The creditor's account is blocked");

        assertThat(transfer.countsTowardsDailyLimit()).isFalse();
    }

    @Test
    void aCancelledTransferDoesNotCountTowardsTheDailyLimit() {
        Transfer transfer = transfer();
        transfer.authorize();
        transfer.cancel();

        assertThat(transfer.countsTowardsDailyLimit()).isFalse();
    }

    // R11

    @Test
    void anAuthorizedTransferCanBeExecuted() {
        Transfer transfer = transfer();
        transfer.authorize();
        transfer.execute();

        assertThat(transfer.status()).isEqualTo(TransferStatus.EXECUTED);
    }

    @Test
    void anExecutedTransferCannotBeCancelled() {
        Transfer transfer = transfer();
        transfer.authorize();
        transfer.execute();

        assertThatThrownBy(transfer::cancel).isInstanceOf(IllegalTransitionException.class);
    }

    // Added to complete line and branch coverage (step 2 of the method)

    @Test
    void aTransferWithoutRemittanceInformationHasAnEmptyOne() {
        Transfer transfer = Transfer.create(DEBTOR, CREDITOR, AMOUNT, FEE, null, NOW, TODAY);

        assertThat(transfer.remittanceInfo()).isEmpty();
    }

    @Test
    void aStoredTransferIsRestoredWithItsState() {
        UUID id = UUID.randomUUID();

        Transfer restored = Transfer.restore(id, DEBTOR, CREDITOR, AMOUNT, FEE, "March rent", NOW, TODAY,
                TransferStatus.REJECTED, "The creditor's account is blocked", 3);

        assertThat(restored.id()).isEqualTo(id);
        assertThat(restored.fee()).isEqualTo(FEE);
        assertThat(restored.remittanceInfo()).isEqualTo("March rent");
        assertThat(restored.createdAt()).isEqualTo(NOW);
        assertThat(restored.executionDate()).isEqualTo(TODAY);
        assertThat(restored.status()).isEqualTo(TransferStatus.REJECTED);
        assertThat(restored.rejectionReason()).isEqualTo("The creditor's account is blocked");
        assertThat(restored.version()).isEqualTo(3L);
    }

    @Test
    void aTransferNotYetAuthorizedIsNotDue() {
        assertThat(transfer().isDueOn(TODAY)).isFalse();
    }

    // Added in the revision (step 4 of the method)

    @Test
    void aTransferWithoutFeeIsAccepted() {
        Transfer transfer = Transfer.create(DEBTOR, CREDITOR, AMOUNT, Money.euro("0.00"), "March rent", NOW, TODAY);

        assertThat(transfer.status()).isEqualTo(TransferStatus.CREATED);
    }

    @Test
    void aTransferOfZeroIsRefused() {
        assertThatThrownBy(() -> Transfer.create(DEBTOR, CREDITOR, Money.euro("0.00"), FEE, "March rent", NOW, TODAY))
                .isInstanceOf(InvalidAmountException.class);
    }

    @Test
    void remittanceInformationOfExactly140CharactersIsAccepted() {
        Transfer transfer = Transfer.create(DEBTOR, CREDITOR, AMOUNT, FEE, "x".repeat(140), NOW, TODAY);

        assertThat(transfer.remittanceInfo()).hasSize(140);
    }
}
