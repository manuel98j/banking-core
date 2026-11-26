package io.github.manuel98j.banking.domain.exception;

public class CurrencyMismatchException extends DomainRuleViolationException {

    public CurrencyMismatchException(String message) {
        super(message);
    }
}
