package io.github.manuel98j.banking.adapter.in.web;

import io.github.manuel98j.banking.application.port.in.AccountBlockingUseCase;
import io.github.manuel98j.banking.domain.model.Account;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Operations of the back-office operator on accounts. Authentication is out of the
 * scope of the case study, so these endpoints are not restricted to operators.
 */
@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountBlockingUseCase accountBlocking;

    public AccountController(AccountBlockingUseCase accountBlocking) {
        this.accountBlocking = accountBlocking;
    }

    @PostMapping("/{iban}/block")
    public AccountResponse block(@PathVariable String iban) {
        return AccountResponse.from(accountBlocking.block(iban));
    }

    @PostMapping("/{iban}/unblock")
    public AccountResponse unblock(@PathVariable String iban) {
        return AccountResponse.from(accountBlocking.unblock(iban));
    }

    public record AccountResponse(String iban, boolean active, String balance) {

        static AccountResponse from(Account account) {
            return new AccountResponse(account.iban().value(), account.isActive(),
                    account.balance().value().toPlainString());
        }
    }
}
