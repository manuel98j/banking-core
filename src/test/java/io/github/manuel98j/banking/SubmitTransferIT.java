package io.github.manuel98j.banking;

import io.github.manuel98j.banking.application.port.in.SubmitTransferUseCase;
import io.github.manuel98j.banking.application.port.in.SubmitTransferUseCase.SubmitTransferCommand;
import io.github.manuel98j.banking.application.port.out.AccountRepository;
import io.github.manuel98j.banking.application.port.out.TransferRepository;
import io.github.manuel98j.banking.domain.model.Account;
import io.github.manuel98j.banking.domain.model.Iban;
import io.github.manuel98j.banking.domain.model.Money;
import io.github.manuel98j.banking.domain.model.Transfer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

/** The whole submission, from the use case to PostgreSQL, with the real configuration. */
@SpringBootTest(properties = "banking.execution.cron=-")
@Import(PostgresContainerConfiguration.class)
class SubmitTransferIT {

    private static final Logger LOG = LoggerFactory.getLogger(SubmitTransferIT.class);

    private static final ZoneId ROME = ZoneId.of("Europe/Rome");
    private static final String DEBTOR = "IT60X0542811101000000123456";
    private static final String CREDITOR = "DE89370400440532013000";
    private static final Money INITIAL_BALANCE = Money.euro("1000.00");

    /**
     * Wednesday 3 March 2027 at 10:00. With the real clock the branches covered by these tests,
     * and so the coverage of the build, would depend on the day: on a closing day there is one more.
     */
    @TestBean
    private Clock clock;

    @Autowired
    private SubmitTransferUseCase submitTransfer;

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
        accounts.save(new Account(Iban.of(DEBTOR), "John Smith", INITIAL_BALANCE));
    }

    @Test
    void storesTheDebitAndTheTransferTogether() {
        Transfer transfer = submitTransfer.submit(new SubmitTransferCommand(DEBTOR, CREDITOR, "100.00", "Invoice 12"));

        assertThat(balance()).isEqualTo(Money.euro("899.50"));
        assertThat(jdbc.queryForObject("SELECT status FROM transfer WHERE id = ?", String.class, transfer.id()))
                .isEqualTo("AUTHORIZED");
    }

    /**
     * The debit is stored before the transfer: if storing the transfer fails, the
     * transaction must undo the debit as well.
     */
    @Test
    void aFailureAfterTheDebitRollsTheDebitBack() {
        doThrow(new IllegalStateException("Simulated failure while storing the transfer"))
                .when(transfers).save(any());

        assertThatThrownBy(() -> submitTransfer.submit(
                new SubmitTransferCommand(DEBTOR, CREDITOR, "100.00", "Invoice 12")))
                .isInstanceOf(IllegalStateException.class);

        assertThat(balance()).isEqualTo(INITIAL_BALANCE);
    }

    /**
     * Concurrent submissions on the same account: with optimistic locking some of them
     * fail, but no debit is ever lost and every stored transfer matches a debit.
     */
    @Test
    void concurrentSubmissionsNeverLoseADebit() throws Exception {
        int attempts = 8;
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> outcomes = new ArrayList<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(attempts)) {
            for (int i = 0; i < attempts; i++) {
                outcomes.add(pool.submit(() -> {
                    start.await();
                    try {
                        submitTransfer.submit(new SubmitTransferCommand(DEBTOR, CREDITOR, "100.00", "Concurrent"));
                        return true;
                    } catch (OptimisticLockingFailureException e) {
                        return false;
                    }
                }));
            }
            start.countDown();
        }
        int succeeded = 0;
        for (Future<Boolean> outcome : outcomes) {
            if (outcome.get(30, SECONDS)) {
                succeeded++;
            }
        }

        LOG.info("Concurrent submissions: {} attempted, {} stored, {} refused for a concurrent update",
                attempts, succeeded, attempts - succeeded);

        Money debited = Money.euro("100.50").times(BigDecimal.valueOf(succeeded));
        assertThat(succeeded).isPositive();
        assertThat(balance()).isEqualTo(INITIAL_BALANCE.minus(debited));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM transfer", Integer.class)).isEqualTo(succeeded);
    }

    private Money balance() {
        return accounts.findByIban(Iban.of(DEBTOR)).orElseThrow().balance();
    }
}
