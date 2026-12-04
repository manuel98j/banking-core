package io.github.manuel98j.banking;

import io.github.manuel98j.banking.application.port.in.AccountBlockingUseCase;
import io.github.manuel98j.banking.application.port.in.CancelTransferUseCase;
import io.github.manuel98j.banking.application.port.in.ExecuteDueTransfersUseCase;
import io.github.manuel98j.banking.application.port.in.ExecuteDueTransfersUseCase.ExecutionReport;
import io.github.manuel98j.banking.application.port.in.ExecuteDueTransfersUseCase.Failure;
import io.github.manuel98j.banking.application.port.in.SubmitTransferUseCase;
import io.github.manuel98j.banking.application.port.in.SubmitTransferUseCase.SubmitTransferCommand;
import io.github.manuel98j.banking.application.port.out.AccountRepository;
import io.github.manuel98j.banking.application.port.out.TransferRepository;
import io.github.manuel98j.banking.domain.model.Account;
import io.github.manuel98j.banking.domain.model.Iban;
import io.github.manuel98j.banking.domain.model.Money;
import io.github.manuel98j.banking.domain.model.Transfer;
import io.github.manuel98j.banking.domain.rules.TransferSettlement;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

/**
 * Cancellation, daily execution and account blocking, from the use cases to PostgreSQL,
 * with the real configuration. The scheduler is disabled: the tests start the execution
 * themselves.
 */
@SpringBootTest(properties = "banking.execution.cron=-")
@Import(PostgresContainerConfiguration.class)
class TransferLifecycleIT {

    private static final ZoneId ROME = ZoneId.of("Europe/Rome");
    private static final String DEBTOR = "IT60X0542811101000000123456";
    private static final String INTERNAL_CREDITOR = "DE89370400440532013000";
    private static final String OTHER_BANK_CREDITOR = "NL91ABNA0417164300";

    /** Wednesday 3 March 2027 at 10:00, before the cut-off time: the transfers submitted are due today. */
    @TestBean
    private Clock clock;

    @Autowired
    private SubmitTransferUseCase submitTransfer;

    @Autowired
    private CancelTransferUseCase cancelTransfer;

    @Autowired
    private ExecuteDueTransfersUseCase executeDueTransfers;

    @Autowired
    private AccountBlockingUseCase accountBlocking;

    @Autowired
    private AccountRepository accounts;

    @Autowired
    private JdbcTemplate jdbc;

    /** The real repository; individual tests can make it fail. */
    @MockitoSpyBean
    private TransferRepository transfers;

    static Clock clock() {
        return Clock.fixed(LocalDateTime.of(2027, 3, 3, 10, 0).atZone(ROME).toInstant(), ROME);
    }

    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM transfer");
        jdbc.update("DELETE FROM account");
        accounts.save(new Account(Iban.of(DEBTOR), "John Smith", Money.euro("1000.00")));
        accounts.save(new Account(Iban.of(INTERNAL_CREDITOR), "Jane Doe", Money.euro("200.00")));
    }

    @Test
    void aDueTransferCreditsTheCreditorsAccount() {
        Transfer transfer = submit(INTERNAL_CREDITOR);

        ExecutionReport report = executeDueTransfers.executeDueTransfers();

        assertThat(report.executed()).isEqualTo(1);
        assertThat(statusOf(transfer)).isEqualTo("EXECUTED");
        assertThat(balanceOf(DEBTOR)).isEqualTo(Money.euro("899.50"));
        assertThat(balanceOf(INTERNAL_CREDITOR)).isEqualTo(Money.euro("300.00"));
    }

    @Test
    void aTransferTowardsAnotherBankIsConsideredSent() {
        Transfer transfer = submit(OTHER_BANK_CREDITOR);

        ExecutionReport report = executeDueTransfers.executeDueTransfers();

        assertThat(report.executed()).isEqualTo(1);
        assertThat(statusOf(transfer)).isEqualTo("EXECUTED");
        assertThat(balanceOf(DEBTOR)).isEqualTo(Money.euro("899.50"));
    }

    @Test
    void aTransferTowardsABlockedAccountIsRejectedAndRefunded() {
        Transfer transfer = submit(INTERNAL_CREDITOR);
        accountBlocking.block(INTERNAL_CREDITOR);

        ExecutionReport report = executeDueTransfers.executeDueTransfers();

        assertThat(report.rejected()).isEqualTo(1);
        assertThat(statusOf(transfer)).isEqualTo("REJECTED");
        assertThat(jdbc.queryForObject("SELECT rejection_reason FROM transfer WHERE id = ?", String.class,
                transfer.id())).isEqualTo(TransferSettlement.CREDITOR_ACCOUNT_BLOCKED);
        assertThat(balanceOf(DEBTOR)).isEqualTo(Money.euro("1000.00"));
        assertThat(balanceOf(INTERNAL_CREDITOR)).isEqualTo(Money.euro("200.00"));
    }

    @Test
    void aCancelledTransferIsRefundedAndNeverExecuted() {
        Transfer transfer = submit(INTERNAL_CREDITOR);

        cancelTransfer.cancel(transfer.id());
        ExecutionReport report = executeDueTransfers.executeDueTransfers();

        assertThat(report.executed()).isZero();
        assertThat(statusOf(transfer)).isEqualTo("CANCELLED");
        assertThat(balanceOf(DEBTOR)).isEqualTo(Money.euro("1000.00"));
        assertThat(balanceOf(INTERNAL_CREDITOR)).isEqualTo(Money.euro("200.00"));
    }

    /**
     * The creditor is credited before the transfer is stored: if storing the transfer
     * fails, the transaction must undo the credit, and the transfer is left for the next run.
     */
    @Test
    void aFailureDuringTheExecutionRollsTheCreditBack() {
        Transfer transfer = submit(INTERNAL_CREDITOR);
        doThrow(new IllegalStateException("Simulated failure while storing the transfer"))
                .when(transfers).save(any());

        ExecutionReport report = executeDueTransfers.executeDueTransfers();

        assertThat(report.failures()).extracting(Failure::transferId).containsExactly(transfer.id());
        assertThat(statusOf(transfer)).isEqualTo("AUTHORIZED");
        assertThat(balanceOf(INTERNAL_CREDITOR)).isEqualTo(Money.euro("200.00"));
    }

    /** Same as above for the refund of a cancellation. */
    @Test
    void aFailureDuringTheCancellationRollsTheRefundBack() {
        Transfer transfer = submit(INTERNAL_CREDITOR);
        doThrow(new IllegalStateException("Simulated failure while storing the transfer"))
                .when(transfers).save(any());

        assertThatThrownBy(() -> cancelTransfer.cancel(transfer.id())).isInstanceOf(IllegalStateException.class);

        assertThat(statusOf(transfer)).isEqualTo("AUTHORIZED");
        assertThat(balanceOf(DEBTOR)).isEqualTo(Money.euro("899.50"));
    }

    private Transfer submit(String creditor) {
        return submitTransfer.submit(new SubmitTransferCommand(DEBTOR, creditor, "100.00", "Invoice 12"));
    }

    private String statusOf(Transfer transfer) {
        return jdbc.queryForObject("SELECT status FROM transfer WHERE id = ?", String.class, transfer.id());
    }

    private Money balanceOf(String iban) {
        return accounts.findByIban(Iban.of(iban)).orElseThrow().balance();
    }
}
