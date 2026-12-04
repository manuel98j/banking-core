package io.github.manuel98j.banking.application.service;

import io.github.manuel98j.banking.application.port.in.CancelTransferUseCase;
import io.github.manuel98j.banking.application.port.out.AccountRepository;
import io.github.manuel98j.banking.application.port.out.TransferRepository;
import io.github.manuel98j.banking.domain.exception.AccountNotFoundException;
import io.github.manuel98j.banking.domain.exception.TransferNotFoundException;
import io.github.manuel98j.banking.domain.model.Account;
import io.github.manuel98j.banking.domain.model.Transfer;
import io.github.manuel98j.banking.domain.rules.TransferSettlement;

import java.util.UUID;

/**
 * Cancels a transfer that has not been executed yet and gives amount and fee back to
 * the debtor. The refund and the cancelled transfer must be stored together.
 */
public class CancelTransferService implements CancelTransferUseCase {

    private final AccountRepository accounts;
    private final TransferRepository transfers;
    private final TransferSettlement settlement;

    public CancelTransferService(AccountRepository accounts, TransferRepository transfers,
                                 TransferSettlement settlement) {
        this.accounts = accounts;
        this.transfers = transfers;
        this.settlement = settlement;
    }

    @Override
    public Transfer cancel(UUID transferId) {
        Transfer transfer = transfers.findById(transferId)
                .orElseThrow(() -> new TransferNotFoundException("No transfer with id " + transferId));
        Account debtorAccount = accounts.findByIban(transfer.debtor())
                .orElseThrow(() -> new AccountNotFoundException("No account with IBAN " + transfer.debtor()));

        settlement.cancel(transfer, debtorAccount);

        accounts.save(debtorAccount);
        transfers.save(transfer);
        return transfer;
    }
}
