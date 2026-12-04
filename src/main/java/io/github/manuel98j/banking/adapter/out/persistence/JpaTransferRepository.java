package io.github.manuel98j.banking.adapter.out.persistence;

import io.github.manuel98j.banking.application.port.out.TransferRepository;
import io.github.manuel98j.banking.domain.model.Iban;
import io.github.manuel98j.banking.domain.model.Money;
import io.github.manuel98j.banking.domain.model.Transfer;
import io.github.manuel98j.banking.domain.model.TransferStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Currency;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** {@link TransferRepository} on PostgreSQL through JPA. */
public class JpaTransferRepository implements TransferRepository {

    private static final Currency EURO = Currency.getInstance("EUR");

    /** Taken from the domain rule, so that the query does not repeat it. */
    private static final List<TransferStatus> COUNTING_TOWARDS_DAILY_LIMIT = Arrays.stream(TransferStatus.values())
            .filter(TransferStatus::countsTowardsDailyLimit)
            .toList();

    private final TransferJpaRepository rows;

    public JpaTransferRepository(TransferJpaRepository rows) {
        this.rows = rows;
    }

    @Override
    public void save(Transfer transfer) {
        rows.save(TransferEntity.from(transfer));
    }

    @Override
    public Optional<Transfer> findById(UUID id) {
        return rows.findById(id).map(TransferEntity::toDomain);
    }

    /** Like the rest of the case study, daily totals are in euro. */
    @Override
    public Money totalSubmittedOn(Iban debtor, LocalDate day) {
        LocalDateTime start = day.atStartOfDay();
        BigDecimal total = rows.sumAmounts(debtor.value(), start, start.plusDays(1), COUNTING_TOWARDS_DAILY_LIMIT);
        return total == null ? Money.zeroEuro() : Money.of(total, EURO);
    }

    /** The query applies the rule of {@link Transfer#isDueOn}: authorized, execution date up to the day. */
    @Override
    public List<UUID> findIdsDueOn(LocalDate day) {
        return rows.findIdsWithExecutionDateUpTo(TransferStatus.AUTHORIZED, day);
    }
}
