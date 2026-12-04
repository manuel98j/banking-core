package io.github.manuel98j.banking.config;

import io.github.manuel98j.banking.application.port.in.CancelTransferUseCase;
import io.github.manuel98j.banking.domain.model.Transfer;
import org.springframework.transaction.support.TransactionOperations;

import java.util.UUID;

/**
 * Runs every cancellation in one database transaction, so that the refund to the
 * debtor and the cancelled transfer are stored together or not at all.
 */
final class TransactionalCancelTransferUseCase implements CancelTransferUseCase {

    private final CancelTransferUseCase delegate;
    private final TransactionOperations transactions;

    TransactionalCancelTransferUseCase(CancelTransferUseCase delegate, TransactionOperations transactions) {
        this.delegate = delegate;
        this.transactions = transactions;
    }

    @Override
    public Transfer cancel(UUID transferId) {
        return transactions.execute(status -> delegate.cancel(transferId));
    }
}
