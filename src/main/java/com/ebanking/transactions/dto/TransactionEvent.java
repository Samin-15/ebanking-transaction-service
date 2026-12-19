package com.ebanking.transactions.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDate;

/**
 * Immutable DTO representing the raw JSON payload consumed from the Kafka transactions topic.
 *
 * @param id                 Unique transaction identifier (matches the Kafka record key).
 * @param amountWithCurrency Combined currency code and signed amount (e.g., "GBP 100-" or "CHF 75").
 * @param iban               Account IBAN associated with the transaction.
 * @param valueDate          Booking/value date formatted as dd-MM-yyyy.
 * @param description        Human-readable payment narrative.
 */
public record TransactionEvent(
    @JsonProperty("id") String id,
    @JsonProperty("amount") String amountWithCurrency,
    @JsonProperty("iban") String iban,
    @JsonProperty("valueDate") @JsonFormat(pattern = "dd-MM-yyyy") LocalDate valueDate,
    @JsonProperty("description") String description
) {}

