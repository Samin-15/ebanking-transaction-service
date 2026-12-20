package com.ebanking.transactions.controller;

import com.ebanking.transactions.config.SecurityConfig;
import com.ebanking.transactions.dto.TransactionItemResponse;
import com.ebanking.transactions.dto.TransactionPageResponse;
import com.ebanking.transactions.service.TransactionQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * API contract and security tests verifying JWT authentication, request parameter validation,
 * and JSON response schema.
 */
@WebMvcTest(TransactionController.class)
@Import(SecurityConfig.class)
class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TransactionQueryService queryService;

    @Test
    void returnsUnauthorizedWhenJwtIsMissing() throws Exception {
        mockMvc.perform(get("/api/v1/transactions")
                        .param("month", "2020-10"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void returnsBadRequestWhenMonthFormatIsInvalid() throws Exception {
        mockMvc.perform(get("/api/v1/transactions")
                        .with(jwt().jwt(token -> token.subject("P-0123456789")))
                        .param("month", "10-2020"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returnsPaginatedTransactionsAndTotalsForAuthenticatedCustomer() throws Exception {
        TransactionPageResponse mockResponse = new TransactionPageResponse(
                "P-0123456789",
                "2020-10",
                "CHF",
                0,
                20,
                1,
                1,
                new BigDecimal("0.00"),
                new BigDecimal("112.00"),
                List.of(new TransactionItemResponse(
                        "tx-1",
                        "CH93-0000-0000-0000-0000-0",
                        new BigDecimal("-100.00"),
                        "GBP",
                        LocalDate.of(2020, 10, 1),
                        "Online payment GBP"
                ))
        );

        when(queryService.getMonthlyTransactions("P-0123456789", YearMonth.of(2020, 10), "CHF", 0, 20))
                .thenReturn(mockResponse);

        mockMvc.perform(get("/api/v1/transactions")
                        .with(jwt().jwt(token -> token.subject("P-0123456789")))
                        .param("month", "2020-10")
                        .param("targetCurrency", "CHF"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value("P-0123456789"))
                .andExpect(jsonPath("$.totalCredit").value(0.00))
                .andExpect(jsonPath("$.totalDebit").value(112.00))
                .andExpect(jsonPath("$.transactions[0].id").value("tx-1"));
    }
}
