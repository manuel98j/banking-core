package io.github.manuel98j.banking.adapter.out.memory;

import io.github.manuel98j.banking.application.port.out.TransferRepository;
import io.github.manuel98j.banking.domain.model.Iban;
import io.github.manuel98j.banking.domain.model.Money;
import io.github.manuel98j.banking.domain.model.Transfer;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** In-memory implementation used by the unit tests, which need no database. */
public class InMemoryTransferRepository implements TransferRepository {

    private final Map<UUID, Transfer> transfers = new ConcurrentHashMap<>();

    @Override
    public void save(Transfer transfer) {
        transfers.put(transfer.id(), transfer);
    }

    @Override
    public Optional<Transfer> findById(UUID id) {
        return Optional.ofNullable(transfers.get(id));
    }

    @Override
    public Money totalSubmittedOn(Iban debtor, LocalDate day) {
        return transfers.values().stream()
                .filter(t -> t.debtor().equals(debtor))
                .filter(t -> t.createdAt().toLocalDate().equals(day))
                .filter(Transfer::countsTowardsDailyLimit)
                .map(Transfer::amount)
                .reduce(Money.zeroEuro(), Money::plus);
    }

    @Override
    public List<UUID> findIdsDueOn(LocalDate day) {
        return transfers.values().stream()
                .filter(t -> t.isDueOn(day))
                .sorted(Comparator.comparing(Transfer::createdAt).thenComparing(Transfer::id))
                .map(Transfer::id)
                .toList();
    }
}
