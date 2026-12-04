package io.github.manuel98j.banking.adapter.out.persistence;

import io.github.manuel98j.banking.domain.model.TransferStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Spring Data access to the {@code transfer} table. */
public interface TransferJpaRepository extends JpaRepository<TransferEntity, UUID> {

    /**
     * Sum of the amounts of the debtor's transfers created in {@code [from, to)} with
     * one of the given statuses, or {@code null} if there are none.
     */
    @Query("""
            select sum(t.amount) from TransferEntity t
            where t.debtorIban = :debtorIban
              and t.createdAt >= :from and t.createdAt < :to
              and t.status in :statuses""")
    BigDecimal sumAmounts(@Param("debtorIban") String debtorIban, @Param("from") LocalDateTime from,
                          @Param("to") LocalDateTime to, @Param("statuses") Collection<TransferStatus> statuses);

    /** Identifiers of the transfers with the given status and an execution date up to {@code day}, oldest first. */
    @Query("""
            select t.id from TransferEntity t
            where t.status = :status and t.executionDate <= :day
            order by t.createdAt, t.id""")
    List<UUID> findIdsWithExecutionDateUpTo(@Param("status") TransferStatus status, @Param("day") LocalDate day);
}
