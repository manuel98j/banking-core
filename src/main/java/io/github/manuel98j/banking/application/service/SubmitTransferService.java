package io.github.manuel98j.banking.application.service;

import io.github.manuel98j.banking.application.port.in.SubmitTransferUseCase;
import io.github.manuel98j.banking.application.port.out.AccountRepository;
import io.github.manuel98j.banking.application.port.out.TransferRepository;
import io.github.manuel98j.banking.domain.exception.AccountNotFoundException;
import io.github.manuel98j.banking.domain.model.Account;
import io.github.manuel98j.banking.domain.model.Iban;
import io.github.manuel98j.banking.domain.model.Money;
import io.github.manuel98j.banking.domain.model.Transfer;
import io.github.manuel98j.banking.domain.rules.BusinessCalendar;
import io.github.manuel98j.banking.domain.rules.FeeCalculator;
import io.github.manuel98j.banking.domain.rules.LimitPolicy;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Coordinates the domain rules for submitting a credit transfer: limit checks,
 * fee and execution date calculation, debit of the debtor's account and
 * authorization.
 *
 * <p>It does not depend on Spring: dependencies come through the constructor
 * and the current time from a {@link Clock}, so tests stay deterministic.
 */
public class SubmitTransferService implements SubmitTransferUseCase {

    private final AccountRepository accounts;
    private final TransferRepository transfers;
    private final LimitPolicy limits;
    private final FeeCalculator fees;
    private final BusinessCalendar calendar;
    private final Clock clock;

    public SubmitTransferService(AccountRepository accounts, TransferRepository transfers, LimitPolicy limits,
                                 FeeCalculator fees, BusinessCalendar calendar, Clock clock) {
        this.accounts = accounts;
        this.transfers = transfers;
        this.limits = limits;
        this.fees = fees;
        this.calendar = calendar;
        this.clock = clock;
    }

    @Override
    public Transfer submit(SubmitTransferCommand command) {
        Iban debtor = Iban.of(command.debtorIban());
        Iban creditor = Iban.of(command.creditorIban());
        Money amount = Money.euro(command.amount());
        LocalDateTime now = LocalDateTime.now(clock);

        Account account = accounts.findByIban(debtor)
                .orElseThrow(() -> new AccountNotFoundException("No account with IBAN " + debtor));

        Money alreadySubmitted = transfers.totalSubmittedOn(debtor, now.toLocalDate());
        limits.check(amount, alreadySubmitted);

        Money fee = fees.calculate(creditor, amount);
        LocalDate executionDate = calendar.executionDate(now);
        Transfer transfer = Transfer.create(debtor, creditor, amount, fee,
                command.remittanceInfo(), now, executionDate);

        account.debit(transfer.totalDebit());
        transfer.authorize();

        accounts.save(account);
        transfers.save(transfer);
        return transfer;
    }
}
