package io.github.manuel98j.banking.domain.rules;

import io.github.manuel98j.banking.domain.exception.AccountInactiveException;
import io.github.manuel98j.banking.domain.exception.IllegalTransitionException;
import io.github.manuel98j.banking.domain.model.Account;
import io.github.manuel98j.banking.domain.model.Iban;
import io.github.manuel98j.banking.domain.model.Money;
import io.github.manuel98j.banking.domain.model.Transfer;
import io.github.manuel98j.banking.domain.model.TransferStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TransferSettlementTest {

    private static final Iban DEBTOR = Iban.of("IT60X0542811101000000123456");
    private static final Iban CREDITOR = Iban.of("DE89370400440532013000");
    private static final Iban OTHER = Iban.of("NL91ABNA0417164300");
    private static final LocalDateTime SUBMITTED_AT = LocalDateTime.of(2027, 3, 1, 10, 0);
    private static final LocalDate EXECUTION_DATE = LocalDate.of(2027, 3, 3);

    private final TransferSettlement settlement = new TransferSettlement();

    private Account debtorAccount;
    private Account creditorAccount;
    private Transfer transfer;

    /** The debtor had 1000.00 and was debited 100.50 when the transfer was authorized. */
    @BeforeEach
    void setUp() {
        debtorAccount = new Account(DEBTOR, "John Smith", Money.euro("899.50"));
        creditorAccount = new Account(CREDITOR, "Jane Doe", Money.euro("200.00"));
        transfer = Transfer.create(DEBTOR, CREDITOR, Money.euro("100.00"), Money.euro("0.50"),
                "Invoice 12", SUBMITTED_AT, EXECUTION_DATE);
        transfer.authorize();
    }

    @Test
    void cancellingAnAuthorizedTransferRefundsAmountAndFee() {
        settlement.cancel(transfer, debtorAccount);

        assertThat(transfer.status()).isEqualTo(TransferStatus.CANCELLED);
        assertThat(debtorAccount.balance()).isEqualTo(Money.euro("1000.00"));
    }

    @Test
    void cancellingATransferNotYetAuthorizedRefundsNothing() {
        Transfer created = Transfer.create(DEBTOR, CREDITOR, Money.euro("100.00"), Money.euro("0.50"),
                "Invoice 12", SUBMITTED_AT, EXECUTION_DATE);

        settlement.cancel(created, debtorAccount);

        assertThat(created.status()).isEqualTo(TransferStatus.CANCELLED);
        assertThat(debtorAccount.balance()).isEqualTo(Money.euro("899.50"));
    }

    @Test
    void anExecutedTransferCannotBeCancelled() {
        settlement.executeTowardsOtherBank(transfer, EXECUTION_DATE);

        assertThatThrownBy(() -> settlement.cancel(transfer, debtorAccount))
                .isInstanceOf(IllegalTransitionException.class);
        assertThat(debtorAccount.balance()).isEqualTo(Money.euro("899.50"));
    }

    @Test
    void aTransferCannotBeCancelledWhileTheDebtorsAccountIsBlocked() {
        debtorAccount.block();

        assertThatThrownBy(() -> settlement.cancel(transfer, debtorAccount))
                .isInstanceOf(AccountInactiveException.class);
        assertThat(transfer.status()).isEqualTo(TransferStatus.AUTHORIZED);
    }

    @Test
    void cancellingWithAnotherAccountIsAProgrammingError() {
        Account other = new Account(OTHER, "Someone else", Money.euro("10.00"));

        assertThatThrownBy(() -> settlement.cancel(transfer, other))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(transfer.status()).isEqualTo(TransferStatus.AUTHORIZED);
        assertThat(other.balance()).isEqualTo(Money.euro("10.00"));
    }

    @Test
    void executionCreditsTheAmountWithoutTheFee() {
        Account credited = settlement.executeTowardsAccount(transfer, EXECUTION_DATE, debtorAccount, creditorAccount);

        assertThat(credited).isSameAs(creditorAccount);
        assertThat(transfer.status()).isEqualTo(TransferStatus.EXECUTED);
        assertThat(creditorAccount.balance()).isEqualTo(Money.euro("300.00"));
        assertThat(debtorAccount.balance()).isEqualTo(Money.euro("899.50"));
    }

    @Test
    void aTransferMissedOnItsExecutionDateIsExecutedLater() {
        settlement.executeTowardsAccount(transfer, EXECUTION_DATE.plusDays(1), debtorAccount, creditorAccount);

        assertThat(transfer.status()).isEqualTo(TransferStatus.EXECUTED);
    }

    @Test
    void aTransferIsNotExecutedBeforeItsExecutionDate() {
        assertThatThrownBy(() -> settlement.executeTowardsAccount(
                transfer, EXECUTION_DATE.minusDays(1), debtorAccount, creditorAccount))
                .isInstanceOf(IllegalTransitionException.class);
        assertThat(transfer.status()).isEqualTo(TransferStatus.AUTHORIZED);
        assertThat(creditorAccount.balance()).isEqualTo(Money.euro("200.00"));
    }

    @Test
    void aTransferNotAuthorizedIsNotExecuted() {
        Transfer created = Transfer.create(DEBTOR, CREDITOR, Money.euro("100.00"), Money.euro("0.50"),
                "Invoice 12", SUBMITTED_AT, EXECUTION_DATE);

        assertThatThrownBy(() -> settlement.executeTowardsAccount(
                created, EXECUTION_DATE, debtorAccount, creditorAccount))
                .isInstanceOf(IllegalTransitionException.class);
        assertThat(created.status()).isEqualTo(TransferStatus.CREATED);
        assertThat(creditorAccount.balance()).isEqualTo(Money.euro("200.00"));
    }

    @Test
    void aTransferTowardsABlockedAccountIsRejectedAndRefunded() {
        creditorAccount.block();

        Account credited = settlement.executeTowardsAccount(transfer, EXECUTION_DATE, debtorAccount, creditorAccount);

        assertThat(credited).isSameAs(debtorAccount);
        assertThat(transfer.status()).isEqualTo(TransferStatus.REJECTED);
        assertThat(transfer.rejectionReason()).isEqualTo(TransferSettlement.CREDITOR_ACCOUNT_BLOCKED);
        assertThat(debtorAccount.balance()).isEqualTo(Money.euro("1000.00"));
        assertThat(creditorAccount.balance()).isEqualTo(Money.euro("200.00"));
    }

    @Test
    void aRejectionCannotBeRefundedWhileTheDebtorsAccountIsBlocked() {
        creditorAccount.block();
        debtorAccount.block();

        assertThatThrownBy(() -> settlement.executeTowardsAccount(
                transfer, EXECUTION_DATE, debtorAccount, creditorAccount))
                .isInstanceOf(AccountInactiveException.class);
        assertThat(transfer.status()).isEqualTo(TransferStatus.AUTHORIZED);
        assertThat(transfer.rejectionReason()).isNull();
    }

    @Test
    void executingWithTheWrongAccountsIsAProgrammingError() {
        Account other = new Account(OTHER, "Someone else", Money.euro("10.00"));

        assertThatThrownBy(() -> settlement.executeTowardsAccount(transfer, EXECUTION_DATE, other, creditorAccount))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> settlement.executeTowardsAccount(transfer, EXECUTION_DATE, debtorAccount, other))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(transfer.status()).isEqualTo(TransferStatus.AUTHORIZED);
        assertThat(creditorAccount.balance()).isEqualTo(Money.euro("200.00"));
        assertThat(other.balance()).isEqualTo(Money.euro("10.00"));
    }

    @Test
    void aTransferTowardsAnotherBankIsExecutedFromItsExecutionDateOn() {
        assertThatThrownBy(() -> settlement.executeTowardsOtherBank(transfer, EXECUTION_DATE.minusDays(1)))
                .isInstanceOf(IllegalTransitionException.class);

        settlement.executeTowardsOtherBank(transfer, EXECUTION_DATE);

        assertThat(transfer.status()).isEqualTo(TransferStatus.EXECUTED);
    }
}
