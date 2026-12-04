package io.github.manuel98j.banking.adapter.in.web;

import io.github.manuel98j.banking.adapter.out.memory.InMemoryAccountRepository;
import io.github.manuel98j.banking.application.service.AccountBlockingService;
import io.github.manuel98j.banking.domain.model.Account;
import io.github.manuel98j.banking.domain.model.Iban;
import io.github.manuel98j.banking.domain.model.Money;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AccountControllerTest {

    private static final String IBAN = "IT60X0542811101000000123456";

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        InMemoryAccountRepository accounts = new InMemoryAccountRepository();
        accounts.save(new Account(Iban.of(IBAN), "Account A", Money.euro("1000.00")));

        mockMvc = MockMvcBuilders.standaloneSetup(new AccountController(new AccountBlockingService(accounts)))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void blocksAndUnblocksAnAccount() throws Exception {
        mockMvc.perform(post("/api/accounts/{iban}/block", IBAN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.iban").value(IBAN))
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.balance").value("1000.00"));

        mockMvc.perform(post("/api/accounts/{iban}/unblock", IBAN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void anUnknownAccountReturns404() throws Exception {
        mockMvc.perform(post("/api/accounts/{iban}/block", "NL91ABNA0417164300"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Account not found"));
    }

    @Test
    void anInvalidIbanReturns422() throws Exception {
        mockMvc.perform(post("/api/accounts/{iban}/block", "IT00X0542811101000000123456"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.violation").value("InvalidIbanException"));
    }
}
