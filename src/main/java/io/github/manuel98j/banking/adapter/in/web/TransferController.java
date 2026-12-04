package io.github.manuel98j.banking.adapter.in.web;

import io.github.manuel98j.banking.application.port.in.CancelTransferUseCase;
import io.github.manuel98j.banking.application.port.in.SubmitTransferUseCase;
import io.github.manuel98j.banking.application.port.in.SubmitTransferUseCase.SubmitTransferCommand;
import io.github.manuel98j.banking.domain.model.Transfer;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/transfers")
public class TransferController {

    private final SubmitTransferUseCase submitTransfer;
    private final CancelTransferUseCase cancelTransfer;

    public TransferController(SubmitTransferUseCase submitTransfer, CancelTransferUseCase cancelTransfer) {
        this.submitTransfer = submitTransfer;
        this.cancelTransfer = cancelTransfer;
    }

    @PostMapping
    public ResponseEntity<TransferResponse> submit(@Valid @RequestBody TransferRequest request) {
        Transfer transfer = submitTransfer.submit(new SubmitTransferCommand(
                request.debtorIban(), request.creditorIban(), request.amount(), request.remittanceInfo()));
        return ResponseEntity.status(HttpStatus.CREATED).body(TransferResponse.from(transfer));
    }

    @PostMapping("/{id}/cancel")
    public TransferResponse cancel(@PathVariable UUID id) {
        return TransferResponse.from(cancelTransfer.cancel(id));
    }

    public record TransferRequest(
            @NotBlank String debtorIban,
            @NotBlank String creditorIban,
            @NotBlank String amount,
            @Size(max = Transfer.MAX_REMITTANCE_INFO_LENGTH) String remittanceInfo) {
    }

    public record TransferResponse(UUID id, String status, String amount, String fee,
                                   LocalDate executionDate) {

        static TransferResponse from(Transfer transfer) {
            return new TransferResponse(transfer.id(), transfer.status().name(),
                    transfer.amount().value().toPlainString(),
                    transfer.fee().value().toPlainString(),
                    transfer.executionDate());
        }
    }
}
