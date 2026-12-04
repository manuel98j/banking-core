package io.github.manuel98j.banking.application.service;

import io.github.manuel98j.banking.application.port.in.AccountBlockingUseCase;
import io.github.manuel98j.banking.application.port.out.AccountRepository;
import io.github.manuel98j.banking.domain.exception.AccountNotFoundException;
import io.github.manuel98j.banking.domain.model.Account;
import io.github.manuel98j.banking.domain.model.Iban;

import java.util.function.Consumer;

/**
 * Blocks and unblocks accounts. Only the account changes and storing it is atomic on its
 * own, so no transaction is needed around the use case; optimistic locking still
 * prevents overwriting a concurrent change.
 */
public class AccountBlockingService implements AccountBlockingUseCase {

    private final AccountRepository accounts;

    public AccountBlockingService(AccountRepository accounts) {
        this.accounts = accounts;
    }

    @Override
    public Account block(String iban) {
        return change(iban, Account::block);
    }

    @Override
    public Account unblock(String iban) {
        return change(iban, Account::unblock);
    }

    private Account change(String rawIban, Consumer<Account> change) {
        Iban iban = Iban.of(rawIban);
        Account account = accounts.findByIban(iban)
                .orElseThrow(() -> new AccountNotFoundException("No account with IBAN " + iban));
        change.accept(account);
        accounts.save(account);
        return account;
    }
}
