package io.github.manuel98j.banking.adapter.out.persistence;

import io.github.manuel98j.banking.PostgresContainerConfiguration;
import io.github.manuel98j.banking.application.port.out.AccountRepository;
import io.github.manuel98j.banking.application.port.out.TransferRepository;
import io.github.manuel98j.banking.domain.model.Account;
import io.github.manuel98j.banking.domain.model.Iban;
import io.github.manuel98j.banking.domain.model.Money;
import io.github.manuel98j.banking.domain.model.Transfer;
import io.github.manuel98j.banking.domain.model.TransferStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The JPA adapters against a real PostgreSQL, through the application ports. No
 * test-managed transaction: every repository call commits on its own, as in
 * production, so optimistic locking really takes place.
 */
@SpringBootTest(properties = "banking.execution.cron=-")
@Import(PostgresContainerConfiguration.class)
class PersistenceIT {

    private static final Iban DEBTOR = Iban.of("IT60X0542811101000000123456");
    private static final Iban OTHER_DEBTOR = Iban.of("NL91ABNA0417164300");
    private static final Iban CREDITOR = Iban.of("DE89370400440532013000");
    private static final LocalDateTime MORNING = LocalDateTime.of(2027, 3, 3, 9, 0);

    @Autowired
    private AccountRepository accounts;

    @Autowired
    private TransferRepository transfers;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM transfer");
        jdbc.update("DELETE FROM account");
        accounts.save(new Account(DEBTOR, "John Smith", Money.euro("1000.00")));
    }

    @Test
    void storesAndLoadsAnAccount() {
        Account loaded = accounts.findByIban(DEBTOR).orElseThrow();

        assertThat(loaded.holder()).isEqualTo("John Smith");
        assertThat(loaded.balance()).isEqualTo(Money.euro("1000.00"));
        assertThat(loaded.isActive()).isTrue();
        assertThat(loaded.version()).isZero();
    }

    @Test
    void anUnknownAccountIsNotFound() {
        assertThat(accounts.findByIban(OTHER_DEBTOR)).isEmpty();
    }

    @Test
    void everyUpdateIncrementsTheVersion() {
        Account account = accounts.findByIban(DEBTOR).orElseThrow();
        account.debit(Money.euro("100.00"));
        accounts.save(account);

        Account reloaded = accounts.findByIban(DEBTOR).orElseThrow();
        assertThat(reloaded.balance()).isEqualTo(Money.euro("900.00"));
        assertThat(reloaded.version()).isEqualTo(1L);
    }

    @Test
    void aStaleAccountCannotBeStored() {
        Account first = accounts.findByIban(DEBTOR).orElseThrow();
        Account second = accounts.findByIban(DEBTOR).orElseThrow();
        first.debit(Money.euro("600.00"));
        second.debit(Money.euro("600.00"));
        accounts.save(first);

        assertThatThrownBy(() -> accounts.save(second)).isInstanceOf(OptimisticLockingFailureException.class);
        assertThat(accounts.findByIban(DEBTOR).orElseThrow().balance()).isEqualTo(Money.euro("400.00"));
    }

    @Test
    void storesAndLoadsATransfer() {
        Transfer transfer = transfer(DEBTOR, "250.00", MORNING);
        transfer.reject("Creditor unreachable");
        transfers.save(transfer);

        Transfer loaded = transfers.findById(transfer.id()).orElseThrow();

        assertThat(loaded).usingRecursiveComparison().ignoringFields("version").isEqualTo(transfer);
        assertThat(loaded.status()).isEqualTo(TransferStatus.REJECTED);
        assertThat(loaded.version()).isZero();
    }

    @Test
    void theDailyTotalCountsOnlyTheDebtorsTransfersOfThatDay() {
        accounts.save(new Account(OTHER_DEBTOR, "Jane Doe", Money.euro("1000.00")));
        transfers.save(transfer(DEBTOR, "100.00", MORNING));
        transfers.save(transfer(DEBTOR, "50.00", MORNING.withHour(23).withMinute(59)));
        transfers.save(transfer(DEBTOR, "70.00", MORNING.plusDays(1).withHour(0)));
        transfers.save(transfer(DEBTOR, "30.00", MORNING.minusDays(1)));
        transfers.save(transfer(OTHER_DEBTOR, "40.00", MORNING));
        Transfer rejected = transfer(DEBTOR, "20.00", MORNING);
        rejected.reject("Creditor unreachable");
        transfers.save(rejected);
        Transfer cancelled = transfer(DEBTOR, "10.00", MORNING);
        cancelled.cancel();
        transfers.save(cancelled);

        assertThat(transfers.totalSubmittedOn(DEBTOR, MORNING.toLocalDate())).isEqualTo(Money.euro("150.00"));
    }

    @Test
    void theDailyTotalIsZeroWithoutTransfers() {
        assertThat(transfers.totalSubmittedOn(DEBTOR, MORNING.toLocalDate())).isEqualTo(Money.zeroEuro());
    }

    @Test
    void theDueTransfersAreTheAuthorizedOnesUpToTheDayOldestFirst() {
        Transfer dueToday = authorized(MORNING, MORNING.toLocalDate());
        Transfer missedYesterday = authorized(MORNING.minusDays(2), MORNING.toLocalDate().minusDays(1));
        authorized(MORNING, MORNING.toLocalDate().plusDays(1));
        Transfer executed = Transfer.create(DEBTOR, CREDITOR, Money.euro("1.00"), Money.euro("0.50"), "x",
                MORNING, MORNING.toLocalDate());
        executed.authorize();
        executed.execute();
        transfers.save(executed);
        transfers.save(transfer(DEBTOR, "1.00", MORNING));

        assertThat(transfers.findIdsDueOn(MORNING.toLocalDate()))
                .containsExactly(missedYesterday.id(), dueToday.id());
    }

    private Transfer authorized(LocalDateTime createdAt, LocalDate executionDate) {
        Transfer transfer = Transfer.create(DEBTOR, CREDITOR, Money.euro("1.00"), Money.euro("0.50"), "x",
                createdAt, executionDate);
        transfer.authorize();
        transfers.save(transfer);
        return transfer;
    }

    private static Transfer transfer(Iban debtor, String amount, LocalDateTime createdAt) {
        return Transfer.create(debtor, CREDITOR, Money.euro(amount), Money.euro("0.50"), "Invoice 12",
                createdAt, createdAt.toLocalDate());
    }
}
