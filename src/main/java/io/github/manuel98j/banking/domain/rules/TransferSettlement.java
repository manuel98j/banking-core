package io.github.manuel98j.banking.domain.rules;

import io.github.manuel98j.banking.domain.exception.IllegalTransitionException;
import io.github.manuel98j.banking.domain.model.Account;
import io.github.manuel98j.banking.domain.model.Iban;
import io.github.manuel98j.banking.domain.model.Transfer;
import io.github.manuel98j.banking.domain.model.TransferStatus;

import java.time.LocalDate;

/**
 * Effects on the accounts when a transfer leaves the authorized state: execution,
 * rejection at execution time and cancellation.
 *
 * <p>The debtor is debited when the transfer is authorized, so a transfer that ends
 * without being executed gives amount and fee back to the debtor. Nothing can be
 * debited or credited on a blocked account, refunds included.
 *
 * <p>Every operation does first what may fail: when it fails, the transfer and the
 * accounts are left as they were.
 */
public final class TransferSettlement {

    /** Reason recorded on a transfer rejected because the creditor's account is blocked. */
    public static final String CREDITOR_ACCOUNT_BLOCKED = "The creditor's account is blocked";

    /**
     * Cancels a transfer at the debtor's request. An authorized transfer is refunded in
     * full, fee included.
     */
    public void cancel(Transfer transfer, Account debtorAccount) {
        requireAccountOf(transfer.debtor(), debtorAccount);
        if (transfer.status() == TransferStatus.AUTHORIZED) {
            debtorAccount.credit(transfer.totalDebit());
        }
        transfer.cancel();
    }

    /**
     * Executes a due transfer whose creditor holds an account at another bank. Payment
     * circuits are out of scope: the transfer is considered sent.
     */
    public void executeTowardsOtherBank(Transfer transfer, LocalDate day) {
        requireDue(transfer, day);
        transfer.execute();
    }

    /**
     * Executes a due transfer whose creditor holds an account in this system. The
     * creditor receives the amount, while the fee stays with the bank. If the creditor's
     * account is blocked, the transfer is rejected and refunded in full instead.
     *
     * @return the account credited, which must be stored: the creditor's, or the
     *         debtor's when the transfer is rejected
     */
    public Account executeTowardsAccount(Transfer transfer, LocalDate day,
                                         Account debtorAccount, Account creditorAccount) {
        requireAccountOf(transfer.debtor(), debtorAccount);
        requireAccountOf(transfer.creditor(), creditorAccount);
        requireDue(transfer, day);
        if (creditorAccount.isActive()) {
            creditorAccount.credit(transfer.amount());
            transfer.execute();
            return creditorAccount;
        }
        debtorAccount.credit(transfer.totalDebit());
        transfer.reject(CREDITOR_ACCOUNT_BLOCKED);
        return debtorAccount;
    }

    private static void requireDue(Transfer transfer, LocalDate day) {
        if (!transfer.isDueOn(day)) {
            throw new IllegalTransitionException("Transfer " + transfer.id() + " is not due on " + day
                    + ": status " + transfer.status() + ", execution date " + transfer.executionDate());
        }
    }

    private static void requireAccountOf(Iban iban, Account account) {
        if (!account.iban().equals(iban)) {
            throw new IllegalArgumentException("Account " + account.iban() + " given instead of " + iban);
        }
    }
}
