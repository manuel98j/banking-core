package io.github.manuel98j.banking.config;

import io.github.manuel98j.banking.application.port.in.ExecuteTransferUseCase;
import io.github.manuel98j.banking.domain.model.Transfer;
import org.springframework.transaction.support.TransactionOperations;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Runs the execution of each transfer in its own database transaction: the credit (or
 * the refund) and the new status of the transfer are stored together or not at all,
 * and a failure undoes only the transfer that caused it.
 */
final class TransactionalExecuteTransferUseCase implements ExecuteTransferUseCase {

    private final ExecuteTransferUseCase delegate;
    private final TransactionOperations transactions;

    TransactionalExecuteTransferUseCase(ExecuteTransferUseCase delegate, TransactionOperations transactions) {
        this.delegate = delegate;
        this.transactions = transactions;
    }

    @Override
    public Transfer execute(UUID transferId, LocalDate day) {
        return transactions.execute(status -> delegate.execute(transferId, day));
    }
}
