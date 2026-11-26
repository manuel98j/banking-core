package io.github.manuel98j.banking.domain.exception;

public class LimitExceededException extends DomainRuleViolationException {

    public LimitExceededException(String message) {
        super(message);
    }
}
