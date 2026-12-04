package io.github.manuel98j.banking.adapter.in.scheduler;

import io.github.manuel98j.banking.application.port.in.ExecuteDueTransfersUseCase;
import io.github.manuel98j.banking.application.port.in.ExecuteDueTransfersUseCase.ExecutionReport;
import io.github.manuel98j.banking.application.port.in.ExecuteDueTransfersUseCase.Failure;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Starts the execution of due transfers on the schedule {@code banking.execution.cron}:
 * no person starts it, time does.
 */
@Component
public class TransferExecutionScheduler {

    private static final Logger LOG = LoggerFactory.getLogger(TransferExecutionScheduler.class);

    private final ExecuteDueTransfersUseCase executeDueTransfers;

    public TransferExecutionScheduler(ExecuteDueTransfersUseCase executeDueTransfers) {
        this.executeDueTransfers = executeDueTransfers;
    }

    @Scheduled(cron = "${banking.execution.cron}", zone = "${banking.time-zone}")
    public void run() {
        ExecutionReport report = executeDueTransfers.executeDueTransfers();
        if (!report.businessDay()) {
            LOG.info("{} is not a business day: no transfer executed", report.day());
            return;
        }
        LOG.info("Transfers due by {}: {} executed, {} rejected, {} failed and left for the next run",
                report.day(), report.executed(), report.rejected(), report.failures().size());
        for (Failure failure : report.failures()) {
            LOG.warn("Transfer {} not executed", failure.transferId(), failure.cause());
        }
    }
}
