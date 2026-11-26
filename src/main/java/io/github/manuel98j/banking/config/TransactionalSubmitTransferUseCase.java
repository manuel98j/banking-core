package io.github.manuel98j.banking.config;

import io.github.manuel98j.banking.application.port.in.SubmitTransferUseCase;
import io.github.manuel98j.banking.domain.model.Transfer;
import org.springframework.transaction.support.TransactionOperations;

/**
 * Runs every transfer submission in one database transaction, so that the debit
 * of the account and the new transfer are stored together or not at all. Being a
 * decorator, it keeps the application service free of Spring.
 */
final class TransactionalSubmitTransferUseCase implements SubmitTransferUseCase {

    private final SubmitTransferUseCase delegate;
    private final TransactionOperations transactions;

    TransactionalSubmitTransferUseCase(SubmitTransferUseCase delegate, TransactionOperations transactions) {
        this.delegate = delegate;
        this.transactions = transactions;
    }

    @Override
    public Transfer submit(SubmitTransferCommand command) {
        return transactions.execute(status -> delegate.submit(command));
    }
}
