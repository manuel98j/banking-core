package io.github.manuel98j.banking.application.port.in;

import io.github.manuel98j.banking.domain.model.Transfer;

/** Use case: an account holder submits a credit transfer from their own account. */
public interface SubmitTransferUseCase {

    Transfer submit(SubmitTransferCommand command);

    record SubmitTransferCommand(String debtorIban, String creditorIban,
                                 String amount, String remittanceInfo) {
    }
}
