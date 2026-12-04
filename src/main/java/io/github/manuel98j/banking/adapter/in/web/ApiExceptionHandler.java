package io.github.manuel98j.banking.adapter.in.web;

import io.github.manuel98j.banking.domain.exception.AccountNotFoundException;
import io.github.manuel98j.banking.domain.exception.DomainRuleViolationException;
import io.github.manuel98j.banking.domain.exception.TransferNotFoundException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Maps domain rule violations and concurrent updates to RFC 9457 responses (problem details). */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final int UNPROCESSABLE_CONTENT = 422;
    private static final int NOT_FOUND = 404;
    private static final int CONFLICT = 409;

    @ExceptionHandler(AccountNotFoundException.class)
    public ProblemDetail accountNotFound(AccountNotFoundException e) {
        return problem(NOT_FOUND, "Account not found", e);
    }

    @ExceptionHandler(TransferNotFoundException.class)
    public ProblemDetail transferNotFound(TransferNotFoundException e) {
        return problem(NOT_FOUND, "Transfer not found", e);
    }

    @ExceptionHandler(DomainRuleViolationException.class)
    public ProblemDetail domainRuleViolated(DomainRuleViolationException e) {
        return problem(UNPROCESSABLE_CONTENT, "Domain rule violated", e);
    }

    /**
     * Another operation changed the same account in the meantime. The detail is fixed
     * on purpose: the persistence message names internal classes and the IBAN.
     */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ProblemDetail concurrentUpdate(OptimisticLockingFailureException e) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(CONFLICT),
                "The account was changed by another operation at the same time; the request can be retried");
        detail.setTitle("Concurrent update");
        return detail;
    }

    private static ProblemDetail problem(int status, String title, RuntimeException e) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(status), e.getMessage());
        detail.setTitle(title);
        detail.setProperty("violation", e.getClass().getSimpleName());
        return detail;
    }
}
