package io.github.manuel98j.banking.domain.exception;

public class InsufficientFundsException extends DomainRuleViolationException {

    public InsufficientFundsException(String message) {
        super(message);
    }
}
