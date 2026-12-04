package io.github.manuel98j.banking.application.port.in;

import io.github.manuel98j.banking.domain.model.Transfer;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Executes one transfer, if it is due on the given day. It is the step of
 * {@link ExecuteDueTransfersUseCase} that runs for every due transfer, each time in a
 * transaction of its own.
 */
public interface ExecuteTransferUseCase {

    Transfer execute(UUID transferId, LocalDate day);
}
