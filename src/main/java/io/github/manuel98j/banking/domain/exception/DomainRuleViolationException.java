package io.github.manuel98j.banking.domain.exception;

/** Root of all domain rule violations. */
public abstract class DomainRuleViolationException extends RuntimeException {

    protected DomainRuleViolationException(String message) {
        super(message);
    }
}
