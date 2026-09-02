package com.aravind.ledger.controller;

import com.aravind.ledger.entity.Account;
import com.aravind.ledger.exception.AccountNotFoundException;
import com.aravind.ledger.service.AccountService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AccountController.class)
class AccountControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AccountService accountService;

    @Test
    void createAccount_validRequest_returns201WithBody() throws Exception {
        Account saved = new Account("ACC-9001", "Aravind Ashok", new BigDecimal("500.00"));
        when(accountService.createAccount(org.mockito.ArgumentMatchers.any())).thenReturn(saved);

        String body = """
                {"accountNumber":"ACC-9001","ownerName":"Aravind Ashok","openingBalance":500.00}
                """;

        mockMvc.perform(post("/api/accounts").contentType("application/json").content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accountNumber").value("ACC-9001"))
                .andExpect(jsonPath("$.balance").value(500.00));
    }

    @Test
    void createAccount_negativeOpeningBalance_returns400() throws Exception {
        String body = """
                {"accountNumber":"ACC-9002","ownerName":"Aravind Ashok","openingBalance":-5.00}
                """;

        mockMvc.perform(post("/api/accounts").contentType("application/json").content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getAccount_found_returns200() throws Exception {
        Account account = new Account("ACC-1", "Owner", BigDecimal.TEN);
        when(accountService.getAccount(1L)).thenReturn(account);

        mockMvc.perform(get("/api/accounts/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value("ACC-1"));
    }

    @Test
    void getAccount_notFound_returns404() throws Exception {
        when(accountService.getAccount(99L)).thenThrow(new AccountNotFoundException(99L));

        mockMvc.perform(get("/api/accounts/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void listAccounts_returnsAllAsJsonArray() throws Exception {
        when(accountService.listAccounts()).thenReturn(List.of(
                new Account("ACC-1", "A", BigDecimal.ZERO),
                new Account("ACC-2", "B", BigDecimal.ZERO)));

        mockMvc.perform(get("/api/accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }
}
