package io.github.manuel98j.banking.domain.exception;

public class IllegalTransitionException extends DomainRuleViolationException {

    public IllegalTransitionException(String message) {
        super(message);
    }
}
