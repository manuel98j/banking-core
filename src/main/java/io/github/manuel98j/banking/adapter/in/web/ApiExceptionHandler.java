package io.github.manuel98j.banking.adapter.in.web;

import io.github.manuel98j.banking.domain.exception.AccountNotFoundException;
import io.github.manuel98j.banking.domain.exception.DomainRuleViolationException;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Maps domain rule violations to RFC 9457 responses (problem details). */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final int UNPROCESSABLE_CONTENT = 422;
    private static final int NOT_FOUND = 404;

    @ExceptionHandler(AccountNotFoundException.class)
    public ProblemDetail accountNotFound(AccountNotFoundException e) {
        return problem(NOT_FOUND, "Account not found", e);
    }

    @ExceptionHandler(DomainRuleViolationException.class)
    public ProblemDetail domainRuleViolated(DomainRuleViolationException e) {
        return problem(UNPROCESSABLE_CONTENT, "Domain rule violated", e);
    }

    private static ProblemDetail problem(int status, String title, RuntimeException e) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(status), e.getMessage());
        detail.setTitle(title);
        detail.setProperty("violation", e.getClass().getSimpleName());
        return detail;
    }
}
