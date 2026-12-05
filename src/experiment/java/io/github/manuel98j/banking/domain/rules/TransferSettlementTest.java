package io.github.manuel98j.banking.domain.rules;

import io.github.manuel98j.banking.domain.exception.AccountInactiveException;
import io.github.manuel98j.banking.domain.exception.IllegalTransitionException;
import io.github.manuel98j.banking.domain.model.Account;
import io.github.manuel98j.banking.domain.model.Iban;
import io.github.manuel98j.banking.domain.model.Money;
import io.github.manuel98j.banking.domain.model.Transfer;
import io.github.manuel98j.banking.domain.model.TransferStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Requirements RF6 (cancellation with refund), RF7 (execution on the due date) and
 * RF8 (rejection and refund when the creditor's account is blocked).
 */
class TransferSettlementTest {

    private static final Iban DEBTOR = Iban.of("IT60X0542811101000000123456");
    private static final Iban CREDITOR = Iban.of("DE89370400440532013000");
    private static final LocalDateTime NOW = LocalDateTime.of(2027, 3, 2, 10, 0);
    private static final LocalDate TODAY = NOW.toLocalDate();

    private final TransferSettlement settlement = new TransferSettlement();
    private final Account debtorAccount = new Account(DEBTOR, "Mario Rossi", Money.euro("5000.00"));
    private final Account creditorAccount = new Account(CREDITOR, "Anna Bianchi", Money.euro("2000.00"));

    /** A transfer of 1,000 € plus a 0.50 € fee, authorized and debited, as after its submission. */
    private Transfer authorizedTransfer(LocalDate executionDate) {
        Transfer transfer = Transfer.create(DEBTOR, CREDITOR, Money.euro("1000.00"), Money.euro("0.50"),
                "March rent", NOW, executionDate);
        transfer.authorize();
        debtorAccount.debit(transfer.totalDebit());
        return transfer;
    }

    // RF6

    @Test
    void cancellingAnAuthorizedTransferRefundsTheDebtor() {
        Transfer transfer = authorizedTransfer(TODAY);

        settlement.cancel(transfer, debtorAccount);

        assertThat(transfer.status()).isEqualTo(TransferStatus.CANCELLED);
        assertThat(debtorAccount.balance()).isEqualTo(Money.euro("5000.00"));
    }

    @Test
    void aTransferCannotBeCancelledWhileTheDebtorAccountIsBlocked() {
        Transfer transfer = authorizedTransfer(TODAY);
        debtorAccount.block();

        assertThatThrownBy(() -> settlement.cancel(transfer, debtorAccount))
                .isInstanceOf(AccountInactiveException.class);
    }

    // RF7

    @Test
    void executingTowardsAnAccountOfTheSystemCreditsTheCreditor() {
        Transfer transfer = authorizedTransfer(TODAY);

        Account credited = settlement.executeTowardsAccount(transfer, TODAY, debtorAccount, creditorAccount);

        assertThat(transfer.status()).isEqualTo(TransferStatus.EXECUTED);
        assertThat(creditorAccount.balance()).isEqualTo(Money.euro("3000.00"));
        assertThat(credited).isSameAs(creditorAccount);
    }

    @Test
    void executingTowardsAnotherBankCompletesTheTransfer() {
        Transfer transfer = authorizedTransfer(TODAY);

        settlement.executeTowardsOtherBank(transfer, TODAY);

        assertThat(transfer.status()).isEqualTo(TransferStatus.EXECUTED);
    }

    @Test
    void aTransferIsNotExecutedBeforeItsExecutionDate() {
        Transfer transfer = authorizedTransfer(TODAY.plusWeeks(1));

        assertThatThrownBy(() -> settlement.executeTowardsOtherBank(transfer, TODAY))
                .isInstanceOf(IllegalTransitionException.class);
    }

    // RF8

    @Test
    void aTransferTowardsABlockedAccountIsRejectedAndRefunded() {
        Transfer transfer = authorizedTransfer(TODAY);
        creditorAccount.block();

        Account credited = settlement.executeTowardsAccount(transfer, TODAY, debtorAccount, creditorAccount);

        assertThat(transfer.status()).isEqualTo(TransferStatus.REJECTED);
        assertThat(debtorAccount.balance()).isEqualTo(Money.euro("5000.00"));
        assertThat(credited).isSameAs(debtorAccount);
    }

    // Added to complete line and branch coverage (step 2 of the method)

    @Test
    void cancellingATransferNotYetAuthorizedRefundsNothing() {
        Transfer transfer = Transfer.create(DEBTOR, CREDITOR, Money.euro("1000.00"), Money.euro("0.50"),
                "March rent", NOW, TODAY);

        settlement.cancel(transfer, debtorAccount);

        assertThat(transfer.status()).isEqualTo(TransferStatus.CANCELLED);
        assertThat(debtorAccount.balance()).isEqualTo(Money.euro("5000.00"));
    }

    @Test
    void theAccountGivenMustBeTheDebtorOfTheTransfer() {
        Transfer transfer = authorizedTransfer(TODAY);

        assertThatThrownBy(() -> settlement.cancel(transfer, creditorAccount))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // Added in the revision (step 4 of the method)

    @Test
    void theAccountsGivenMustBeThoseOfTheTransferWhenExecuting() {
        Transfer transfer = authorizedTransfer(TODAY);
        Account otherAccount = new Account(Iban.of("NL91ABNA0417164300"), "Luca Verdi", Money.euro("100.00"));

        assertThatThrownBy(() -> settlement.executeTowardsAccount(transfer, TODAY, otherAccount, creditorAccount))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> settlement.executeTowardsAccount(transfer, TODAY, debtorAccount, otherAccount))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void anInternalTransferIsNotExecutedBeforeItsExecutionDate() {
        Transfer transfer = authorizedTransfer(TODAY.plusWeeks(1));

        assertThatThrownBy(() -> settlement.executeTowardsAccount(transfer, TODAY, debtorAccount, creditorAccount))
                .isInstanceOf(IllegalTransitionException.class);
    }
}
