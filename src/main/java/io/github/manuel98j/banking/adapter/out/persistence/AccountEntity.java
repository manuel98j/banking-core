package io.github.manuel98j.banking.adapter.out.persistence;

import io.github.manuel98j.banking.domain.model.Account;
import io.github.manuel98j.banking.domain.model.Iban;
import io.github.manuel98j.banking.domain.model.Money;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.util.Currency;

/** Row of the {@code account} table. Mapping only: the rules stay in {@link Account}. */
@Entity
@Table(name = "account")
public class AccountEntity {

    @Id
    @Column(name = "iban", length = 34)
    private String iban;

    @Column(name = "holder", nullable = false, length = 140)
    private String holder;

    @Column(name = "balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    protected AccountEntity() {
        // required by JPA
    }

    static AccountEntity from(Account account) {
        AccountEntity entity = new AccountEntity();
        entity.iban = account.iban().value();
        entity.holder = account.holder();
        entity.balance = account.balance().value();
        entity.currency = account.balance().currency().getCurrencyCode();
        entity.active = account.isActive();
        entity.version = account.version();
        return entity;
    }

    Account toDomain() {
        return Account.restore(Iban.of(iban), holder, Money.of(balance, Currency.getInstance(currency)),
                active, version);
    }
}
