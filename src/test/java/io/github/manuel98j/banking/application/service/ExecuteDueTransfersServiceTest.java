package io.github.manuel98j.banking.application.service;

import io.github.manuel98j.banking.adapter.out.memory.InMemoryAccountRepository;
import io.github.manuel98j.banking.adapter.out.memory.InMemoryTransferRepository;
import io.github.manuel98j.banking.application.port.in.ExecuteDueTransfersUseCase.ExecutionReport;
import io.github.manuel98j.banking.application.port.in.ExecuteDueTransfersUseCase.Failure;
import io.github.manuel98j.banking.domain.exception.AccountInactiveException;
import io.github.manuel98j.banking.domain.exception.TransferNotFoundException;
import io.github.manuel98j.banking.domain.model.Account;
import io.github.manuel98j.banking.domain.model.Iban;
import io.github.manuel98j.banking.domain.model.Money;
import io.github.manuel98j.banking.domain.model.Transfer;
import io.github.manuel98j.banking.domain.model.TransferStatus;
import io.github.manuel98j.banking.domain.rules.BusinessCalendar;
import io.github.manuel98j.banking.domain.rules.TransferSettlement;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The daily execution, with the real single-transfer step and in-memory repositories. */
class ExecuteDueTransfersServiceTest {

    private static final ZoneId ROME = ZoneId.of("Europe/Rome");
    private static final Iban DEBTOR = Iban.of("IT60X0542811101000000123456");
    private static final Iban INTERNAL_CREDITOR = Iban.of("DE89370400440532013000");
    private static final Iban OTHER_BANK_CREDITOR = Iban.of("NL91ABNA0417164300");
    /** A Wednesday. */
    private static final LocalDate TODAY = LocalDate.of(2027, 3, 3);
    /** Good Friday 2027: a TARGET closing day on a weekday, when the scheduler still runs. */
    private static final LocalDate GOOD_FRIDAY = LocalDate.of(2027, 3, 26);

    private InMemoryAccountRepository accounts;
    private InMemoryTransferRepository transfers;
    private ExecuteTransferService executeTransfer;

    @BeforeEach
    void setUp() {
        accounts = new InMemoryAccountRepository();
        transfers = new InMemoryTransferRepository();
        executeTransfer = new ExecuteTransferService(accounts, transfers, new TransferSettlement());
        accounts.save(new Account(DEBTOR, "John Smith", Money.euro("1000.00")));
        accounts.save(new Account(INTERNAL_CREDITOR, "Jane Doe", Money.euro("200.00")));
    }

    private ExecuteDueTransfersService serviceOn(LocalDate day) {
        Clock clock = Clock.fixed(day.atTime(16, 30).atZone(ROME).toInstant(), ROME);
        return new ExecuteDueTransfersService(transfers, executeTransfer,
                new BusinessCalendar(LocalTime.of(16, 0), Set.of()), clock);
    }

    /** An authorized transfer of {@code amount} plus 0.50 of fee, debited to the debtor. */
    private Transfer authorized(Iban creditor, String amount, LocalDate executionDate, int minuteSubmitted) {
        LocalDateTime submittedAt = executionDate.minusDays(1).atTime(9, minuteSubmitted);
        Transfer transfer = Transfer.create(DEBTOR, creditor, Money.euro(amount), Money.euro("0.50"), "Invoice",
                submittedAt, executionDate);
        accounts.findByIban(DEBTOR).orElseThrow().debit(transfer.totalDebit());
        transfer.authorize();
        transfers.save(transfer);
        return transfer;
    }

    private TransferStatus statusOf(Transfer transfer) {
        return transfers.findById(transfer.id()).orElseThrow().status();
    }

    private Money balanceOf(Iban iban) {
        return accounts.findByIban(iban).orElseThrow().balance();
    }

    @Test
    void executesTheTransfersDueTodayOrEarlierAndLeavesTheOthers() {
        Transfer dueToday = authorized(INTERNAL_CREDITOR, "100.00", TODAY, 0);
        Transfer missedYesterday = authorized(OTHER_BANK_CREDITOR, "50.00", TODAY.minusDays(1), 1);
        Transfer dueTomorrow = authorized(INTERNAL_CREDITOR, "10.00", TODAY.plusDays(1), 2);

        ExecutionReport report = serviceOn(TODAY).executeDueTransfers();

        assertThat(report).isEqualTo(new ExecutionReport(TODAY, true, 2, 0, List.of()));
        assertThat(statusOf(dueToday)).isEqualTo(TransferStatus.EXECUTED);
        assertThat(statusOf(missedYesterday)).isEqualTo(TransferStatus.EXECUTED);
        assertThat(statusOf(dueTomorrow)).isEqualTo(TransferStatus.AUTHORIZED);
        assertThat(balanceOf(INTERNAL_CREDITOR)).isEqualTo(Money.euro("300.00"));
        assertThat(balanceOf(DEBTOR)).isEqualTo(Money.euro("838.50"));
    }

    @Test
    void rejectsAndRefundsTheTransfersTowardsBlockedAccounts() {
        Transfer transfer = authorized(INTERNAL_CREDITOR, "100.00", TODAY, 0);
        accounts.findByIban(INTERNAL_CREDITOR).orElseThrow().block();

        ExecutionReport report = serviceOn(TODAY).executeDueTransfers();

        assertThat(report.executed()).isZero();
        assertThat(report.rejected()).isEqualTo(1);
        assertThat(statusOf(transfer)).isEqualTo(TransferStatus.REJECTED);
        assertThat(balanceOf(DEBTOR)).isEqualTo(Money.euro("1000.00"));
        assertThat(balanceOf(INTERNAL_CREDITOR)).isEqualTo(Money.euro("200.00"));
    }

    /**
     * The refund of a rejected transfer is impossible while the debtor's account is
     * blocked: that transfer stays authorized and the next one is executed anyway.
     */
    @Test
    void aTransferThatFailsDoesNotStopTheOthers() {
        Transfer failing = authorized(INTERNAL_CREDITOR, "100.00", TODAY, 0);
        Transfer next = authorized(OTHER_BANK_CREDITOR, "50.00", TODAY, 1);
        accounts.findByIban(INTERNAL_CREDITOR).orElseThrow().block();
        accounts.findByIban(DEBTOR).orElseThrow().block();

        ExecutionReport report = serviceOn(TODAY).executeDueTransfers();

        assertThat(report.executed()).isEqualTo(1);
        assertThat(report.rejected()).isZero();
        assertThat(report.failures()).extracting(Failure::transferId).containsExactly(failing.id());
        assertThat(report.failures().getFirst().cause()).isInstanceOf(AccountInactiveException.class);
        assertThat(statusOf(failing)).isEqualTo(TransferStatus.AUTHORIZED);
        assertThat(statusOf(next)).isEqualTo(TransferStatus.EXECUTED);
    }

    @Test
    void nothingIsExecutedOnATargetClosingDay() {
        Transfer transfer = authorized(OTHER_BANK_CREDITOR, "50.00", GOOD_FRIDAY.minusDays(1), 0);

        ExecutionReport report = serviceOn(GOOD_FRIDAY).executeDueTransfers();

        assertThat(report).isEqualTo(new ExecutionReport(GOOD_FRIDAY, false, 0, 0, List.of()));
        assertThat(statusOf(transfer)).isEqualTo(TransferStatus.AUTHORIZED);
    }

    @Test
    void aTransferNoLongerDueIsLeftAsItIs() {
        Transfer transfer = authorized(INTERNAL_CREDITOR, "100.00", TODAY, 0);
        transfer.cancel();

        Transfer result = executeTransfer.execute(transfer.id(), TODAY);

        assertThat(result.status()).isEqualTo(TransferStatus.CANCELLED);
        assertThat(balanceOf(INTERNAL_CREDITOR)).isEqualTo(Money.euro("200.00"));
    }

    @Test
    void anUnknownTransferIsNotFound() {
        assertThatThrownBy(() -> executeTransfer.execute(UUID.randomUUID(), TODAY))
                .isInstanceOf(TransferNotFoundException.class);
    }
}
