package io.github.manuel98j.banking.domain.model;

import io.github.manuel98j.banking.domain.exception.IllegalTransitionException;
import io.github.manuel98j.banking.domain.exception.InvalidAmountException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/** Order to move money from one account to another. */
public final class Transfer {

    /** Maximum length of unstructured remittance information in the SEPA scheme. */
    public static final int MAX_REMITTANCE_INFO_LENGTH = 140;

    private final UUID id;
    private final Iban debtor;
    private final Iban creditor;
    private final Money amount;
    private final Money fee;
    private final String remittanceInfo;
    private final LocalDateTime createdAt;
    private final LocalDate executionDate;
    private final Long version;
    private TransferStatus status;
    private String rejectionReason;

    private Transfer(UUID id, Iban debtor, Iban creditor, Money amount, Money fee, String remittanceInfo,
                     LocalDateTime createdAt, LocalDate executionDate, TransferStatus status,
                     String rejectionReason, Long version) {
        this.id = id;
        this.debtor = debtor;
        this.creditor = creditor;
        this.amount = amount;
        this.fee = fee;
        this.remittanceInfo = remittanceInfo;
        this.createdAt = createdAt;
        this.executionDate = executionDate;
        this.status = status;
        this.rejectionReason = rejectionReason;
        this.version = version;
    }

    public static Transfer create(Iban debtor, Iban creditor, Money amount, Money fee,
                                  String remittanceInfo, LocalDateTime createdAt, LocalDate executionDate) {
        Objects.requireNonNull(debtor, "debtor");
        Objects.requireNonNull(creditor, "creditor");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(fee, "fee");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(executionDate, "executionDate");
        if (!amount.isPositive()) {
            throw new InvalidAmountException("The transfer amount must be positive: " + amount);
        }
        if (fee.isNegative()) {
            throw new InvalidAmountException("The fee cannot be negative: " + fee);
        }
        if (debtor.equals(creditor)) {
            throw new InvalidAmountException("Debtor and creditor are the same account");
        }
        String normalizedRemittanceInfo = remittanceInfo == null ? "" : remittanceInfo.strip();
        if (normalizedRemittanceInfo.length() > MAX_REMITTANCE_INFO_LENGTH) {
            throw new InvalidAmountException(
                    "The remittance information exceeds " + MAX_REMITTANCE_INFO_LENGTH + " characters");
        }
        if (executionDate.isBefore(createdAt.toLocalDate())) {
            throw new InvalidAmountException("The execution date precedes the creation date");
        }
        return new Transfer(UUID.randomUUID(), debtor, creditor, amount, fee, normalizedRemittanceInfo,
                createdAt, executionDate, TransferStatus.CREATED, null, null);
    }

    /**
     * Rebuilds a transfer from its stored state. The creation rules are not
     * checked again: they held when the transfer was created.
     */
    public static Transfer restore(UUID id, Iban debtor, Iban creditor, Money amount, Money fee,
                                   String remittanceInfo, LocalDateTime createdAt, LocalDate executionDate,
                                   TransferStatus status, String rejectionReason, long version) {
        return new Transfer(Objects.requireNonNull(id, "id"), Objects.requireNonNull(debtor, "debtor"),
                Objects.requireNonNull(creditor, "creditor"), Objects.requireNonNull(amount, "amount"),
                Objects.requireNonNull(fee, "fee"), Objects.requireNonNull(remittanceInfo, "remittanceInfo"),
                Objects.requireNonNull(createdAt, "createdAt"), Objects.requireNonNull(executionDate, "executionDate"),
                Objects.requireNonNull(status, "status"), rejectionReason, version);
    }

    public void authorize() {
        transitionTo(TransferStatus.AUTHORIZED);
    }

    public void execute() {
        transitionTo(TransferStatus.EXECUTED);
    }

    public void reject(String reason) {
        transitionTo(TransferStatus.REJECTED);
        this.rejectionReason = reason;
    }

    public void cancel() {
        transitionTo(TransferStatus.CANCELLED);
    }

    /** Amount debited to the debtor: transfer amount plus fee. */
    public Money totalDebit() {
        return amount.plus(fee);
    }

    /**
     * Whether the transfer must be executed on the given day: it is authorized and its
     * execution date is that day or an earlier one (an execution run may have been missed).
     */
    public boolean isDueOn(LocalDate day) {
        return status == TransferStatus.AUTHORIZED && !executionDate.isAfter(day);
    }

    /** See {@link TransferStatus#countsTowardsDailyLimit()}. */
    public boolean countsTowardsDailyLimit() {
        return status.countsTowardsDailyLimit();
    }

    private void transitionTo(TransferStatus next) {
        if (!status.canTransitionTo(next)) {
            throw new IllegalTransitionException(
                    "Transition from " + status + " to " + next + " not allowed for transfer " + id);
        }
        this.status = next;
    }

    public UUID id() {
        return id;
    }

    public Iban debtor() {
        return debtor;
    }

    public Iban creditor() {
        return creditor;
    }

    public Money amount() {
        return amount;
    }

    public Money fee() {
        return fee;
    }

    public String remittanceInfo() {
        return remittanceInfo;
    }

    public LocalDateTime createdAt() {
        return createdAt;
    }

    public LocalDate executionDate() {
        return executionDate;
    }

    public TransferStatus status() {
        return status;
    }

    public String rejectionReason() {
        return rejectionReason;
    }

    /** Version of the stored state this transfer was loaded from; {@code null} if never stored. */
    public Long version() {
        return version;
    }
}
