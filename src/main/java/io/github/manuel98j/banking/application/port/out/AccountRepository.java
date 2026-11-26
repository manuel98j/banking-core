package io.github.manuel98j.banking.application.port.out;

import io.github.manuel98j.banking.domain.model.Account;
import io.github.manuel98j.banking.domain.model.Iban;

import java.util.Optional;

public interface AccountRepository {

    Optional<Account> findByIban(Iban iban);

    void save(Account account);
}
