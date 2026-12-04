package io.github.manuel98j.banking.application.service;

import io.github.manuel98j.banking.adapter.out.memory.InMemoryAccountRepository;
import io.github.manuel98j.banking.adapter.out.memory.InMemoryTransferRepository;
import io.github.manuel98j.banking.domain.exception.AccountInactiveException;
import io.github.manuel98j.banking.domain.exception.TransferNotFoundException;
import io.github.manuel98j.banking.domain.model.Account;
import io.github.manuel98j.banking.domain.model.Iban;
import io.github.manuel98j.banking.domain.model.Money;
import io.github.manuel98j.banking.domain.model.Transfer;
import io.github.manuel98j.banking.domain.model.TransferStatus;
import io.github.manuel98j.banking.domain.rules.TransferSettlement;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CancelTransferServiceTest {

    private static final Iban DEBTOR = Iban.of("IT60X0542811101000000123456");
    private static final Iban CREDITOR = Iban.of("DE89370400440532013000");
    private static final LocalDateTime SUBMITTED_AT = LocalDateTime.of(2027, 3, 3, 10, 0);

    private InMemoryAccountRepository accounts;
    private InMemoryTransferRepository transfers;
    private CancelTransferService service;
    private Transfer transfer;

    /** An authorized transfer of 100.00 plus 0.50 of fee, already debited. */
    @BeforeEach
    void setUp() {
        accounts = new InMemoryAccountRepository();
        transfers = new InMemoryTransferRepository();
        service = new CancelTransferService(accounts, transfers, new TransferSettlement());
        accounts.save(new Account(DEBTOR, "John Smith", Money.euro("899.50")));
        transfer = Transfer.create(DEBTOR, CREDITOR, Money.euro("100.00"), Money.euro("0.50"), "Invoice 12",
                SUBMITTED_AT, SUBMITTED_AT.toLocalDate());
        transfer.authorize();
        transfers.save(transfer);
    }

    @Test
    void cancelsAndRefundsTheDebtor() {
        Transfer cancelled = service.cancel(transfer.id());

        assertThat(cancelled.status()).isEqualTo(TransferStatus.CANCELLED);
        assertThat(transfers.findById(transfer.id()).orElseThrow().status()).isEqualTo(TransferStatus.CANCELLED);
        assertThat(accounts.findByIban(DEBTOR).orElseThrow().balance()).isEqualTo(Money.euro("1000.00"));
    }

    @Test
    void aCancelledTransferNoLongerCountsTowardsTheDailyLimit() {
        service.cancel(transfer.id());

        assertThat(transfers.totalSubmittedOn(DEBTOR, SUBMITTED_AT.toLocalDate())).isEqualTo(Money.zeroEuro());
    }

    @Test
    void anUnknownTransferIsNotFound() {
        assertThatThrownBy(() -> service.cancel(UUID.randomUUID())).isInstanceOf(TransferNotFoundException.class);
    }

    @Test
    void nothingChangesWhenTheDebtorsAccountIsBlocked() {
        accounts.findByIban(DEBTOR).orElseThrow().block();

        assertThatThrownBy(() -> service.cancel(transfer.id())).isInstanceOf(AccountInactiveException.class);
        assertThat(transfers.findById(transfer.id()).orElseThrow().status()).isEqualTo(TransferStatus.AUTHORIZED);
        assertThat(accounts.findByIban(DEBTOR).orElseThrow().balance()).isEqualTo(Money.euro("899.50"));
    }
}
