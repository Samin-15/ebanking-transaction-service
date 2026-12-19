package com.ebanking.transactions.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * API response DTO wrapping a single page of transactions alongside page-level
 * credit and debit totals converted into the requested target currency.
 */
public record TransactionPageResponse(
    String customerId,
    String month,
    String targetCurrency,
    int page,
    int size,
    long totalElements,
    int totalPages,
    BigDecimal totalCredit,
    BigDecimal totalDebit,
    List<TransactionItemResponse> transactions
) {}
