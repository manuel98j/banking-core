package io.github.manuel98j.banking.application.port.in;

import io.github.manuel98j.banking.domain.model.Account;

/**
 * Use case: a back-office operator blocks or unblocks an account. Nothing can be
 * debited or credited on a blocked account, and transfers towards it are rejected
 * when they are executed.
 */
public interface AccountBlockingUseCase {

    Account block(String iban);

    Account unblock(String iban);
}
