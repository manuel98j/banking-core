package io.github.manuel98j.banking.adapter.in.web;

import io.github.manuel98j.banking.domain.exception.AccountNotFoundException;
import io.github.manuel98j.banking.domain.exception.DomainRuleViolationException;
import io.github.manuel98j.banking.domain.exception.TransferNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Maps every error to an RFC 9457 response (problem details). Domain rule violations,
 * concurrent updates and unexpected errors are handled here; the errors raised by Spring
 * MVC itself, such as an incomplete or malformed request (400), by
 * {@link ResponseEntityExceptionHandler}.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    private static final int UNPROCESSABLE_CONTENT = 422;
    private static final int NOT_FOUND = 404;
    private static final int CONFLICT = 409;
    private static final int INTERNAL_SERVER_ERROR = 500;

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

    /**
     * Any other error is a defect: it is logged, and the detail is fixed so that the
     * response shows no internal classes or data.
     */
    @ExceptionHandler(Exception.class)
    public ProblemDetail unexpectedError(Exception e) {
        LOG.error("Unexpected error while handling a request", e);
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(INTERNAL_SERVER_ERROR),
                "The request could not be completed because of an unexpected error");
        detail.setTitle("Unexpected error");
        return detail;
    }

    private static ProblemDetail problem(int status, String title, RuntimeException e) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(status), e.getMessage());
        detail.setTitle(title);
        detail.setProperty("violation", e.getClass().getSimpleName());
        return detail;
    }
}
