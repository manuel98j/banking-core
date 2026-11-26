package io.github.manuel98j.banking.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data access to the {@code account} table, keyed by IBAN. */
public interface AccountJpaRepository extends JpaRepository<AccountEntity, String> {
}
