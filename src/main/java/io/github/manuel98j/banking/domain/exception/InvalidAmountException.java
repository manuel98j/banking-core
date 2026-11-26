package io.github.manuel98j.banking.domain.exception;

public class InvalidAmountException extends DomainRuleViolationException {

    public InvalidAmountException(String message) {
        super(message);
    }
}
