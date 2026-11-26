package io.github.manuel98j.banking.domain.exception;

public class AccountInactiveException extends DomainRuleViolationException {

    public AccountInactiveException(String message) {
        super(message);
    }
}
