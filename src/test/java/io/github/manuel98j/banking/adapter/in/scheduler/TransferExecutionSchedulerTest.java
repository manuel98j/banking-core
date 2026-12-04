package io.github.manuel98j.banking.adapter.in.scheduler;

import io.github.manuel98j.banking.application.port.in.ExecuteDueTransfersUseCase.ExecutionReport;
import io.github.manuel98j.banking.application.port.in.ExecuteDueTransfersUseCase.Failure;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class TransferExecutionSchedulerTest {

    private static final LocalDate DAY = LocalDate.of(2027, 3, 3);

    @Test
    void everyRunExecutesTheDueTransfers() {
        AtomicInteger runs = new AtomicInteger();
        TransferExecutionScheduler scheduler = new TransferExecutionScheduler(() -> {
            runs.incrementAndGet();
            return new ExecutionReport(DAY, true, 1, 0, List.of());
        });

        scheduler.run();
        scheduler.run();

        assertThat(runs).hasValue(2);
    }

    @Test
    void failuresAndClosingDaysAreOnlyLogged() {
        ExecutionReport withFailure = new ExecutionReport(DAY, true, 0, 0,
                List.of(new Failure(UUID.randomUUID(), new IllegalStateException("Simulated failure"))));
        ExecutionReport closingDay = new ExecutionReport(DAY, false, 0, 0, List.of());

        assertThatCode(() -> new TransferExecutionScheduler(() -> withFailure).run()).doesNotThrowAnyException();
        assertThatCode(() -> new TransferExecutionScheduler(() -> closingDay).run()).doesNotThrowAnyException();
    }
}
