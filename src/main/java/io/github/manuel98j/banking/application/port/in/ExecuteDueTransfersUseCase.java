package io.github.manuel98j.banking.application.port.in;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Use case: every business day, after the cut-off time, the scheduler executes the
 * authorized transfers whose execution date has come.
 */
public interface ExecuteDueTransfersUseCase {

    ExecutionReport executeDueTransfers();

    /**
     * Outcome of one run. On a day that is not a business day nothing is executed. The
     * transfers in {@code failures} are still authorized and are tried again by the next run.
     */
    record ExecutionReport(LocalDate day, boolean businessDay, int executed, int rejected,
                           List<Failure> failures) {

        public ExecutionReport {
            failures = List.copyOf(failures);
        }
    }

    record Failure(UUID transferId, RuntimeException cause) {
    }
}
