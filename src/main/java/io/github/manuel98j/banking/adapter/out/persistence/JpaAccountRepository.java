package io.github.manuel98j.banking.adapter.out.persistence;

import io.github.manuel98j.banking.application.port.out.AccountRepository;
import io.github.manuel98j.banking.domain.model.Account;
import io.github.manuel98j.banking.domain.model.Iban;

import java.util.Optional;

/** {@link AccountRepository} on PostgreSQL through JPA. */
public class JpaAccountRepository implements AccountRepository {

    private final AccountJpaRepository rows;

    public JpaAccountRepository(AccountJpaRepository rows) {
        this.rows = rows;
    }

    @Override
    public Optional<Account> findByIban(Iban iban) {
        return rows.findById(iban.value()).map(AccountEntity::toDomain);
    }

    /**
     * Stores the account with optimistic locking: if the stored version is no longer
     * the one the account was loaded with, it fails with an
     * {@link org.springframework.dao.OptimisticLockingFailureException}.
     */
    @Override
    public void save(Account account) {
        rows.save(AccountEntity.from(account));
    }
}
