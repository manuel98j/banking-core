package io.github.manuel98j.banking.adapter.out.persistence;

import io.github.manuel98j.banking.domain.model.Iban;
import io.github.manuel98j.banking.domain.model.Money;
import io.github.manuel98j.banking.domain.model.Transfer;
import io.github.manuel98j.banking.domain.model.TransferStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Currency;
import java.util.UUID;

/**
 * Row of the {@code transfer} table. Mapping only: the rules stay in {@link Transfer}.
 *
 * <p>Amount and fee share a single currency column, so a transfer whose fee is in
 * another currency is refused instead of being stored incorrectly.
 */
@Entity
@Table(name = "transfer")
public class TransferEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "debtor_iban", nullable = false, length = 34)
    private String debtorIban;

    @Column(name = "creditor_iban", nullable = false, length = 34)
    private String creditorIban;

    @Column(name = "amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "fee", nullable = false, precision = 19, scale = 2)
    private BigDecimal fee;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "remittance_info", nullable = false, length = 140)
    private String remittanceInfo;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "execution_date", nullable = false)
    private LocalDate executionDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private TransferStatus status;

    @Column(name = "rejection_reason")
    private String rejectionReason;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    protected TransferEntity() {
        // required by JPA
    }

    static TransferEntity from(Transfer transfer) {
        Currency currency = transfer.amount().currency();
        if (!transfer.fee().currency().equals(currency)) {
            throw new IllegalArgumentException("Amount and fee of transfer " + transfer.id()
                    + " are in different currencies");
        }
        TransferEntity entity = new TransferEntity();
        entity.id = transfer.id();
        entity.debtorIban = transfer.debtor().value();
        entity.creditorIban = transfer.creditor().value();
        entity.amount = transfer.amount().value();
        entity.fee = transfer.fee().value();
        entity.currency = currency.getCurrencyCode();
        entity.remittanceInfo = transfer.remittanceInfo();
        entity.createdAt = transfer.createdAt();
        entity.executionDate = transfer.executionDate();
        entity.status = transfer.status();
        entity.rejectionReason = transfer.rejectionReason();
        entity.version = transfer.version();
        return entity;
    }

    Transfer toDomain() {
        Currency transferCurrency = Currency.getInstance(currency);
        return Transfer.restore(id, Iban.of(debtorIban), Iban.of(creditorIban),
                Money.of(amount, transferCurrency), Money.of(fee, transferCurrency), remittanceInfo,
                createdAt, executionDate, status, rejectionReason, version);
    }
}
