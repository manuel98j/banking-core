package io.github.manuel98j.banking.domain.exception;

public class InvalidIbanException extends DomainRuleViolationException {

    public InvalidIbanException(String message) {
        super(message);
    }
}
