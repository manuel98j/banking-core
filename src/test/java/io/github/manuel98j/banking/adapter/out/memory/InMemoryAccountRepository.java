package io.github.manuel98j.banking.adapter.out.memory;

import io.github.manuel98j.banking.application.port.out.AccountRepository;
import io.github.manuel98j.banking.domain.model.Account;
import io.github.manuel98j.banking.domain.model.Iban;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** In-memory implementation used by the unit tests, which need no database. */
public class InMemoryAccountRepository implements AccountRepository {

    private final Map<Iban, Account> accounts = new ConcurrentHashMap<>();

    @Override
    public Optional<Account> findByIban(Iban iban) {
        return Optional.ofNullable(accounts.get(iban));
    }

    @Override
    public void save(Account account) {
        accounts.put(account.iban(), account);
    }
}
