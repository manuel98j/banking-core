package io.github.manuel98j.banking.domain.exception;

public class AccountNotFoundException extends DomainRuleViolationException {

    public AccountNotFoundException(String message) {
        super(message);
    }
}
