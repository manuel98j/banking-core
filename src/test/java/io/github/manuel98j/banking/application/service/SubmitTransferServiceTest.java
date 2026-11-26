package io.github.manuel98j.banking.application.service;

import io.github.manuel98j.banking.adapter.out.memory.InMemoryAccountRepository;
import io.github.manuel98j.banking.adapter.out.memory.InMemoryTransferRepository;
import io.github.manuel98j.banking.application.port.in.SubmitTransferUseCase.SubmitTransferCommand;
import io.github.manuel98j.banking.domain.exception.AccountNotFoundException;
import io.github.manuel98j.banking.domain.exception.InsufficientFundsException;
import io.github.manuel98j.banking.domain.exception.LimitExceededException;
import io.github.manuel98j.banking.domain.model.Account;
import io.github.manuel98j.banking.domain.model.Iban;
import io.github.manuel98j.banking.domain.model.Money;
import io.github.manuel98j.banking.domain.model.Transfer;
import io.github.manuel98j.banking.domain.model.TransferStatus;
import io.github.manuel98j.banking.domain.rules.BusinessCalendar;
import io.github.manuel98j.banking.domain.rules.FeeCalculator;
import io.github.manuel98j.banking.domain.rules.LimitPolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SubmitTransferServiceTest {

    private static final String DEBTOR = "IT60X0542811101000000123456";
    private static final String CREDITOR = "DE89370400440532013000";
    private static final ZoneId ROME = ZoneId.of("Europe/Rome");

    private InMemoryAccountRepository accounts;
    private InMemoryTransferRepository transfers;

    @BeforeEach
    void setUp() {
        accounts = new InMemoryAccountRepository();
        transfers = new InMemoryTransferRepository();
        accounts.save(new Account(Iban.of(DEBTOR), "Test account", Money.euro("5000.00")));
    }

    private SubmitTransferService serviceAt(LocalDateTime instant) {
        Clock clock = Clock.fixed(instant.atZone(ROME).toInstant(), ROME);
        return new SubmitTransferService(accounts, transfers,
                new LimitPolicy(Money.euro("3000.00"), Money.euro("4000.00")),
                new FeeCalculator(Money.euro("0.50"), new BigDecimal("0.0015"),
                        Money.euro("5.00"), Money.euro("50.00")),
                new BusinessCalendar(LocalTime.of(16, 0), Set.of()),
                clock);
    }

    @Test
    void submitsAndAuthorizesDebitingAmountAndFee() {
        Transfer transfer = serviceAt(LocalDateTime.of(2027, 3, 3, 10, 0))
                .submit(new SubmitTransferCommand(DEBTOR, CREDITOR, "1000.00", "Invoice 12"));

        assertThat(transfer.status()).isEqualTo(TransferStatus.AUTHORIZED);
        assertThat(transfer.executionDate()).isEqualTo(LocalDate.of(2027, 3, 3));
        assertThat(accounts.findByIban(Iban.of(DEBTOR)).orElseThrow().balance()).isEqualTo(Money.euro("3999.50"));
        assertThat(transfers.findById(transfer.id())).contains(transfer);
    }

    @Test
    void dailyLimitTakesAlreadySubmittedTransfersIntoAccount() {
        SubmitTransferService service = serviceAt(LocalDateTime.of(2027, 3, 3, 10, 0));
        service.submit(new SubmitTransferCommand(DEBTOR, CREDITOR, "3000.00", "First"));

        assertThatThrownBy(() -> service.submit(
                new SubmitTransferCommand(DEBTOR, CREDITOR, "1500.00", "Second")))
                .isInstanceOf(LimitExceededException.class);
    }

    @Test
    void rejectsWhenBalanceDoesNotCoverAmountPlusFee() {
        accounts.save(new Account(Iban.of(DEBTOR), "Test account", Money.euro("100.00")));

        assertThatThrownBy(() -> serviceAt(LocalDateTime.of(2027, 3, 3, 10, 0))
                .submit(new SubmitTransferCommand(DEBTOR, CREDITOR, "100.00", "x")))
                .isInstanceOf(InsufficientFundsException.class);
    }

    @Test
    void rejectsWhenAccountDoesNotExist() {
        assertThatThrownBy(() -> serviceAt(LocalDateTime.of(2027, 3, 3, 10, 0))
                .submit(new SubmitTransferCommand(CREDITOR, DEBTOR, "10.00", "x")))
                .isInstanceOf(AccountNotFoundException.class);
    }
}
