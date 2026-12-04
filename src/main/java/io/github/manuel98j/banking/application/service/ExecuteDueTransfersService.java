package io.github.manuel98j.banking.application.service;

import io.github.manuel98j.banking.application.port.in.ExecuteDueTransfersUseCase;
import io.github.manuel98j.banking.application.port.in.ExecuteTransferUseCase;
import io.github.manuel98j.banking.application.port.out.TransferRepository;
import io.github.manuel98j.banking.domain.model.TransferStatus;
import io.github.manuel98j.banking.domain.rules.BusinessCalendar;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Executes the transfers due today, one at a time. Each transfer is executed on its own
 * (in production, in a transaction of its own): if one fails, for example because one of
 * its accounts was changed at the same time, it stays authorized for the next run and
 * the others go ahead.
 */
public class ExecuteDueTransfersService implements ExecuteDueTransfersUseCase {

    private final TransferRepository transfers;
    private final ExecuteTransferUseCase executeTransfer;
    private final BusinessCalendar calendar;
    private final Clock clock;

    public ExecuteDueTransfersService(TransferRepository transfers, ExecuteTransferUseCase executeTransfer,
                                      BusinessCalendar calendar, Clock clock) {
        this.transfers = transfers;
        this.executeTransfer = executeTransfer;
        this.calendar = calendar;
        this.clock = clock;
    }

    @Override
    public ExecutionReport executeDueTransfers() {
        LocalDate today = LocalDate.now(clock);
        if (!calendar.isBusinessDay(today)) {
            return new ExecutionReport(today, false, 0, 0, List.of());
        }

        int executed = 0;
        int rejected = 0;
        List<Failure> failures = new ArrayList<>();
        for (UUID transferId : transfers.findIdsDueOn(today)) {
            try {
                TransferStatus outcome = executeTransfer.execute(transferId, today).status();
                if (outcome == TransferStatus.EXECUTED) {
                    executed++;
                } else if (outcome == TransferStatus.REJECTED) {
                    rejected++;
                }
            } catch (RuntimeException e) {
                // whatever the cause, one transfer must not stop the others
                failures.add(new Failure(transferId, e));
            }
        }
        return new ExecutionReport(today, true, executed, rejected, failures);
    }
}
