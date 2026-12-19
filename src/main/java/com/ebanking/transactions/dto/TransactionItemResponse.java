package com.ebanking.transactions.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * API response DTO representing a single transaction record within a paginated response.
 */
public record TransactionItemResponse(
    String id,
    String iban,
    BigDecimal amount,
    String currency,
    LocalDate valueDate,
    String description
) {}
