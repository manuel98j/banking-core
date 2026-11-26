package io.github.manuel98j.banking.adapter.in.web;

import io.github.manuel98j.banking.adapter.out.memory.InMemoryAccountRepository;
import io.github.manuel98j.banking.adapter.out.memory.InMemoryTransferRepository;
import io.github.manuel98j.banking.application.service.SubmitTransferService;
import io.github.manuel98j.banking.domain.model.Account;
import io.github.manuel98j.banking.domain.model.Iban;
import io.github.manuel98j.banking.domain.model.Money;
import io.github.manuel98j.banking.domain.rules.BusinessCalendar;
import io.github.manuel98j.banking.domain.rules.FeeCalculator;
import io.github.manuel98j.banking.domain.rules.LimitPolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TransferControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ZoneId rome = ZoneId.of("Europe/Rome");
        InMemoryAccountRepository accounts = new InMemoryAccountRepository();
        accounts.save(new Account(Iban.of("IT60X0542811101000000123456"), "Account A", Money.euro("1000.00")));
        SubmitTransferService service = new SubmitTransferService(accounts, new InMemoryTransferRepository(),
                new LimitPolicy(Money.euro("500.00"), Money.euro("800.00")),
                new FeeCalculator(Money.euro("0.50"), new BigDecimal("0.0015"),
                        Money.euro("5.00"), Money.euro("50.00")),
                new BusinessCalendar(LocalTime.of(16, 0), Set.of()),
                Clock.fixed(LocalDateTime.of(2027, 3, 3, 10, 0).atZone(rome).toInstant(), rome));

        mockMvc = MockMvcBuilders.standaloneSetup(new TransferController(service))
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
    void anIncompleteRequestReturns400() throws Exception {
        mockMvc.perform(post("/api/transfers").contentType(MediaType.APPLICATION_JSON).content("""
                        {"debtorIban": "IT60X0542811101000000123456"}
                        """))
                .andExpect(status().isBadRequest());
    }
}
