package io.github.manuel98j.banking.application.port.out;

import io.github.manuel98j.banking.domain.model.Iban;
import io.github.manuel98j.banking.domain.model.Money;
import io.github.manuel98j.banking.domain.model.Transfer;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransferRepository {

    void save(Transfer transfer);

    Optional<Transfer> findById(UUID id);

    /** Sum of the amounts submitted by the debtor on the given day, excluding rejected and cancelled transfers. */
    Money totalSubmittedOn(Iban debtor, LocalDate day);

    /**
     * Identifiers of the transfers due on the given day ({@link Transfer#isDueOn}), oldest
     * submission first.
     */
    List<UUID> findIdsDueOn(LocalDate day);
}
