package io.github.manuel98j.banking.domain.exception;

public class TransferNotFoundException extends DomainRuleViolationException {

    public TransferNotFoundException(String message) {
        super(message);
    }
}
