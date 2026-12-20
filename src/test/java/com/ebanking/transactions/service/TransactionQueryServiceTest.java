package com.ebanking.transactions.service;

import com.ebanking.transactions.dto.TransactionPageResponse;
import com.ebanking.transactions.entity.TransactionEntity;
import com.ebanking.transactions.repository.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * Pure unit tests verifying page-level credit/debit aggregation and currency conversion math.
 */
@ExtendWith(MockitoExtension.class)
class TransactionQueryServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private ExchangeRateService exchangeRateService;

    @InjectMocks
    private TransactionQueryService queryService;

    @Test
    void calculatesTotalCreditAndDebitInTargetCurrencyForRequestedPage() {
        String customerId = "P-0123456789";
        YearMonth month = YearMonth.of(2020, 10);
        LocalDate start = LocalDate.of(2020, 10, 1);
        LocalDate end = LocalDate.of(2020, 10, 31);

        TransactionEntity debitTx = TransactionEntity.builder()
                .id("tx-1")
                .customerId(customerId)
                .iban("CH93-0000-0000-0000-0000-0")
                .amount(new BigDecimal("-100.00"))
                .currency("GBP")
                .valueDate(LocalDate.of(2020, 10, 1))
                .description("Online payment GBP")
                .build();

        TransactionEntity creditTx = TransactionEntity.builder()
                .id("tx-2")
                .customerId(customerId)
                .iban("GB29-NWBK-6016-1331-9268-1")
                .amount(new BigDecimal("200.00"))
                .currency("EUR")
                .valueDate(LocalDate.of(2020, 10, 15))
                .description("Salary credit EUR")
                .build();

        when(transactionRepository.findByCustomerIdAndValueDateBetweenOrderByValueDateDesc(
                customerId, start, end, PageRequest.of(0, 20)))
                .thenReturn(new PageImpl<>(List.of(creditTx, debitTx)));

        when(exchangeRateService.convert(new BigDecimal("-100.00"), "GBP", "CHF"))
                .thenReturn(new BigDecimal("-115.50"));
        when(exchangeRateService.convert(new BigDecimal("200.00"), "EUR", "CHF"))
                .thenReturn(new BigDecimal("190.00"));

        TransactionPageResponse response = queryService.getMonthlyTransactions(customerId, month, "CHF", 0, 20);

        assertThat(response.customerId()).isEqualTo(customerId);
        assertThat(response.totalCredit()).isEqualByComparingTo("190.00");
        assertThat(response.totalDebit()).isEqualByComparingTo("115.50");
        assertThat(response.transactions()).hasSize(2);
    }
}
