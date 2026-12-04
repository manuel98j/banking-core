package io.github.manuel98j.banking.application.service;

import io.github.manuel98j.banking.application.port.in.ExecuteTransferUseCase;
import io.github.manuel98j.banking.application.port.out.AccountRepository;
import io.github.manuel98j.banking.application.port.out.TransferRepository;
import io.github.manuel98j.banking.domain.exception.AccountNotFoundException;
import io.github.manuel98j.banking.domain.exception.TransferNotFoundException;
import io.github.manuel98j.banking.domain.model.Account;
import io.github.manuel98j.banking.domain.model.Transfer;
import io.github.manuel98j.banking.domain.rules.TransferSettlement;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/**
 * Executes one due transfer. If the creditor holds an account in this system, that
 * account is credited, or the transfer is rejected and refunded when the account is
 * blocked; otherwise the transfer is considered sent to the other bank.
 */
public class ExecuteTransferService implements ExecuteTransferUseCase {

    private final AccountRepository accounts;
    private final TransferRepository transfers;
    private final TransferSettlement settlement;

    public ExecuteTransferService(AccountRepository accounts, TransferRepository transfers,
                                  TransferSettlement settlement) {
        this.accounts = accounts;
        this.transfers = transfers;
        this.settlement = settlement;
    }

    @Override
    public Transfer execute(UUID transferId, LocalDate day) {
        Transfer transfer = transfers.findById(transferId)
                .orElseThrow(() -> new TransferNotFoundException("No transfer with id " + transferId));
        if (!transfer.isDueOn(day)) {
            // cancelled or already executed after the due transfers were selected
            return transfer;
        }

        Optional<Account> creditorAccount = accounts.findByIban(transfer.creditor());
        if (creditorAccount.isPresent()) {
            Account debtorAccount = accounts.findByIban(transfer.debtor())
                    .orElseThrow(() -> new AccountNotFoundException("No account with IBAN " + transfer.debtor()));
            accounts.save(settlement.executeTowardsAccount(transfer, day, debtorAccount, creditorAccount.get()));
        } else {
            settlement.executeTowardsOtherBank(transfer, day);
        }

        transfers.save(transfer);
        return transfer;
    }
}
