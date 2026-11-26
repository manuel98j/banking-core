package io.github.manuel98j.banking.domain.model;

import io.github.manuel98j.banking.domain.exception.AccountInactiveException;
import io.github.manuel98j.banking.domain.exception.InsufficientFundsException;
import io.github.manuel98j.banking.domain.exception.InvalidAmountException;

import java.util.Objects;

/**
 * Current account without overdraft: the balance cannot go below zero.
 *
 * <p>Balance consistency under concurrent operations is guaranteed by the
 * persistence layer with optimistic locking: every account carries the
 * {@link #version()} it was loaded with, and storing an account whose version
 * is no longer current fails. Domain rules never read the version.
 */
public final class Account {

    private final Iban iban;
    private final String holder;
    private final Long version;
    private Money balance;
    private boolean active;

    /** Opens a new, active account that has not been stored yet. */
    public Account(Iban iban, String holder, Money initialBalance) {
        this(iban, holder, initialBalance, true, null);
    }

    private Account(Iban iban, String holder, Money balance, boolean active, Long version) {
        this.iban = Objects.requireNonNull(iban, "iban");
        this.holder = Objects.requireNonNull(holder, "holder");
        Objects.requireNonNull(balance, "balance");
        if (balance.isNegative()) {
            throw new InvalidAmountException("The balance cannot be negative");
        }
        this.balance = balance;
        this.active = active;
        this.version = version;
    }

    /** Rebuilds an account from its stored state. */
    public static Account restore(Iban iban, String holder, Money balance, boolean active, long version) {
        return new Account(iban, holder, balance, active, version);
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

    /** Version of the stored state this account was loaded from; {@code null} if never stored. */
    public Long version() {
        return version;
    }
}
