package io.github.manuel98j.banking.adapter.in.web;

import io.github.manuel98j.banking.adapter.out.memory.InMemoryAccountRepository;
import io.github.manuel98j.banking.adapter.out.memory.InMemoryTransferRepository;
import io.github.manuel98j.banking.application.port.in.SubmitTransferUseCase.SubmitTransferCommand;
import io.github.manuel98j.banking.application.service.CancelTransferService;
import io.github.manuel98j.banking.application.service.SubmitTransferService;
import io.github.manuel98j.banking.domain.model.Account;
import io.github.manuel98j.banking.domain.model.Iban;
import io.github.manuel98j.banking.domain.model.Money;
import io.github.manuel98j.banking.domain.model.Transfer;
import io.github.manuel98j.banking.domain.rules.BusinessCalendar;
import io.github.manuel98j.banking.domain.rules.FeeCalculator;
import io.github.manuel98j.banking.domain.rules.LimitPolicy;
import io.github.manuel98j.banking.domain.rules.TransferSettlement;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TransferControllerTest {

    private static final String DEBTOR = "IT60X0542811101000000123456";

    private InMemoryAccountRepository accounts;
    private SubmitTransferService submitService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ZoneId rome = ZoneId.of("Europe/Rome");
        accounts = new InMemoryAccountRepository();
        accounts.save(new Account(Iban.of(DEBTOR), "Account A", Money.euro("1000.00")));
        InMemoryTransferRepository transfers = new InMemoryTransferRepository();
        submitService = new SubmitTransferService(accounts, transfers,
                new LimitPolicy(Money.euro("500.00"), Money.euro("800.00")),
                new FeeCalculator(Money.euro("0.50"), new BigDecimal("0.0015"),
                        Money.euro("5.00"), Money.euro("50.00")),
                new BusinessCalendar(LocalTime.of(16, 0), Set.of()),
                Clock.fixed(LocalDateTime.of(2027, 3, 3, 10, 0).atZone(rome).toInstant(), rome));
        CancelTransferService cancelService = new CancelTransferService(accounts, transfers, new TransferSettlement());

        mockMvc = MockMvcBuilders.standaloneSetup(new TransferController(submitService, cancelService))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void submitsATransfer() throws Exception {
        mockMvc.perform(post("/api/transfers").contentType(MediaType.APPLICATION_JSON).content("""
                        {"debtorIban": "IT60X0542811101000000123456",
                         "creditorIban": "DE89370400440532013000",
                         "amount": "100.00",
                         "remittanceInfo": "Test"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("AUTHORIZED"))
                .andExpect(jsonPath("$.fee").value("0.50"))
                .andExpect(jsonPath("$.executionDate").value("2027-03-03"));
    }

    @Test
    void aDomainRuleViolationReturns422() throws Exception {
        mockMvc.perform(post("/api/transfers").contentType(MediaType.APPLICATION_JSON).content("""
                        {"debtorIban": "IT60X0542811101000000123456",
                         "creditorIban": "DE00370400440532013000",
                         "amount": "100.00"}
                        """))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.violation").value("InvalidIbanException"));
    }

    @Test
    void anUnknownAccountReturns404() throws Exception {
        mockMvc.perform(post("/api/transfers").contentType(MediaType.APPLICATION_JSON).content("""
                        {"debtorIban": "NL91ABNA0417164300",
                         "creditorIban": "DE89370400440532013000",
                         "amount": "10.00"}
                        """))
                .andExpect(status().isNotFound());
    }

    @Test
    void aConcurrentUpdateReturns409WithoutInternalDetails() throws Exception {
        MockMvc conflicting = MockMvcBuilders
                .standaloneSetup(new TransferController(command -> {
                    throw new OptimisticLockingFailureException("Row was updated by another transaction: AccountEntity");
                }, id -> {
                    throw new UnsupportedOperationException();
                }))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();

        conflicting.perform(post("/api/transfers").contentType(MediaType.APPLICATION_JSON).content("""
                        {"debtorIban": "IT60X0542811101000000123456",
                         "creditorIban": "DE89370400440532013000",
                         "amount": "100.00"}
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Concurrent update"))
                .andExpect(jsonPath("$.detail").value(not(containsString("AccountEntity"))));
    }

    @Test
    void anIncompleteRequestReturns400AsProblemDetails() throws Exception {
        mockMvc.perform(post("/api/transfers").contentType(MediaType.APPLICATION_JSON).content("""
                        {"debtorIban": "IT60X0542811101000000123456"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));
    }

    /**
     * Written out in full, these amounts have millions of digits or overflow: the request is
     * refused before the domain tries to round them to two decimal places.
     */
    @ParameterizedTest
    @ValueSource(strings = {"1e600000000", "1E3", "100000000000000000000000000000000"})
    void anAmountThatIsNotAPlainShortNumberReturns400(String amount) throws Exception {
        mockMvc.perform(post("/api/transfers").contentType(MediaType.APPLICATION_JSON).content("""
                        {"debtorIban": "IT60X0542811101000000123456",
                         "creditorIban": "DE89370400440532013000",
                         "amount": "%s"}
                        """.formatted(amount)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    /** PostgreSQL cannot store the null character in a text column. */
    @Test
    void remittanceInfoWithANullCharacterReturns400() throws Exception {
        mockMvc.perform(post("/api/transfers").contentType(MediaType.APPLICATION_JSON).content("""
                        {"debtorIban": "IT60X0542811101000000123456",
                         "creditorIban": "DE89370400440532013000",
                         "amount": "100.00",
                         "remittanceInfo": "Invoice\\u000012"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void aMalformedBodyReturns400AsProblemDetails() throws Exception {
        mockMvc.perform(post("/api/transfers").contentType(MediaType.APPLICATION_JSON).content("{\"debtorIban\":"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void aMalformedTransferIdReturns400AsProblemDetails() throws Exception {
        mockMvc.perform(post("/api/transfers/{id}/cancel", "not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void anUnexpectedErrorReturns500WithoutInternalDetails() throws Exception {
        MockMvc failing = MockMvcBuilders
                .standaloneSetup(new TransferController(command -> {
                    throw new IllegalStateException("Connection to db.internal:5432 refused");
                }, id -> {
                    throw new UnsupportedOperationException();
                }))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();

        failing.perform(post("/api/transfers").contentType(MediaType.APPLICATION_JSON).content("""
                        {"debtorIban": "IT60X0542811101000000123456",
                         "creditorIban": "DE89370400440532013000",
                         "amount": "100.00"}
                        """))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Unexpected error"))
                .andExpect(jsonPath("$.detail").value(not(containsString("db.internal"))));
    }

    @Test
    void cancelsATransferAndRefundsTheDebtor() throws Exception {
        Transfer transfer = submitService.submit(new SubmitTransferCommand(
                DEBTOR, "DE89370400440532013000", "100.00", "Test"));

        mockMvc.perform(post("/api/transfers/{id}/cancel", transfer.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(transfer.id().toString()))
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        assertThat(accounts.findByIban(Iban.of(DEBTOR)).orElseThrow().balance())
                .isEqualTo(Money.euro("1000.00"));
    }

    @Test
    void aTransferCannotBeCancelledTwice() throws Exception {
        Transfer transfer = submitService.submit(new SubmitTransferCommand(
                DEBTOR, "DE89370400440532013000", "100.00", "Test"));
        mockMvc.perform(post("/api/transfers/{id}/cancel", transfer.id())).andExpect(status().isOk());

        mockMvc.perform(post("/api/transfers/{id}/cancel", transfer.id()))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.violation").value("IllegalTransitionException"));
    }

    @Test
    void cancellingAnUnknownTransferReturns404() throws Exception {
        mockMvc.perform(post("/api/transfers/{id}/cancel", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Transfer not found"));
    }
}
