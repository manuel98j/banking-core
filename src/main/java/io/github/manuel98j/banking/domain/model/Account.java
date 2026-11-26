package io.github.manuel98j.banking.domain.model;

import io.github.manuel98j.banking.domain.exception.AccountInactiveException;
import io.github.manuel98j.banking.domain.exception.InsufficientFundsException;
import io.github.manuel98j.banking.domain.exception.InvalidAmountException;

import java.util.Objects;

/**
 * Current account without overdraft: the balance cannot go below zero.
 *
 * <p>Balance consistency under concurrent operations is not handled here but in
 * the persistence layer (optimistic locking), to be introduced together with
 * the JPA adapter.
 */
public final class Account {

    private final Iban iban;
    private final String holder;
    private Money balance;
    private boolean active;

    public Account(Iban iban, String holder, Money initialBalance) {
        this.iban = Objects.requireNonNull(iban, "iban");
        this.holder = Objects.requireNonNull(holder, "holder");
        Objects.requireNonNull(initialBalance, "initialBalance");
        if (initialBalance.isNegative()) {
            throw new InvalidAmountException("The initial balance cannot be negative");
        }
        this.balance = initialBalance;
        this.active = true;
    }

    public void debit(Money amount) {
        ensureActive();
        requirePositive(amount);
        if (!hasSufficientFunds(amount)) {
            throw new InsufficientFundsException(
                    "Insufficient funds on account " + iban + ": available " + balance + ", requested " + amount);
        }
        balance = balance.minus(amount);
    }

    public void credit(Money amount) {
        ensureActive();
        requirePositive(amount);
        balance = balance.plus(amount);
    }

    public boolean hasSufficientFunds(Money amount) {
        return !amount.isGreaterThan(balance);
    }

    public void block() {
        active = false;
    }

    public void unblock() {
        active = true;
    }

    private void ensureActive() {
        if (!active) {
            throw new AccountInactiveException("Account " + iban + " is not active");
        }
    }

    private static void requirePositive(Money amount) {
        if (amount == null || !amount.isPositive()) {
            throw new InvalidAmountException("The amount must be positive: " + amount);
        }
    }

    public Iban iban() {
        return iban;
    }

    public String holder() {
        return holder;
    }

    public Money balance() {
        return balance;
    }

    public boolean isActive() {
        return active;
    }
}
