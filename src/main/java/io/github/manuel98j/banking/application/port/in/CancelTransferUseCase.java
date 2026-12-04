package io.github.manuel98j.banking.application.port.in;

import io.github.manuel98j.banking.domain.model.Transfer;

import java.util.UUID;

/** Use case: an account holder cancels a transfer that has not been executed yet. */
public interface CancelTransferUseCase {

    Transfer cancel(UUID transferId);
}
