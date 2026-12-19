package com.ebanking.transactions.consumer;

import com.ebanking.transactions.dto.TransactionEvent;
import com.ebanking.transactions.entity.AccountOwner;
import com.ebanking.transactions.entity.TransactionEntity;
import com.ebanking.transactions.repository.AccountOwnerRepository;
import com.ebanking.transactions.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Consumes raw transaction events from Kafka, enriches them with the owning customer ID,
 * normalizes currency/amount formatting, and persists them idempotently to PostgreSQL.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TransactionKafkaConsumer {

    private final TransactionRepository transactionRepository;
    private final AccountOwnerRepository accountOwnerRepository;

    /**
     * Listens to the bank-transactions topic and stores each transaction in PostgreSQL.
     * Uses the transaction ID as primary key so re-delivered Kafka messages update cleanly
     * without creating duplicate records.
     */
    @KafkaListener(topics = "bank-transactions", groupId = "transaction-ingestion-group")
    @Transactional
    public void consume(TransactionEvent event) {
        log.info("Received transaction event from Kafka: id={}, iban={}", event.id(), event.iban());

        // Resolve which customer owns the account IBAN
        String customerId = accountOwnerRepository.findById(event.iban())
                .map(AccountOwner::getCustomerId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown IBAN: " + event.iban()));

        // Split combined string (e.g. "GBP 100-") into signed BigDecimal and ISO currency code
        ParsedMoney money = parseAmountAndCurrency(event.amountWithCurrency());

        TransactionEntity entity = TransactionEntity.builder()
                .id(event.id())
                .customerId(customerId)
                .iban(event.iban())
                .amount(money.amount())
                .currency(money.currency())
                .valueDate(event.valueDate())
                .description(event.description())
                .build();

        transactionRepository.save(entity);
        log.info("Saved transaction {} for customer {}", entity.getId(), customerId);
    }

    /**
     * Parses strings in the format "<CURRENCY> <AMOUNT>" where a trailing '-' denotes a debit
     * (e.g., "GBP 100-" -> -100 GBP, "CHF 75" -> +75 CHF).
     */
    private ParsedMoney parseAmountAndCurrency(String raw) {
        String[] parts = raw.trim().split("\\s+");
        if (parts.length != 2) {
            throw new IllegalArgumentException("Invalid amount format: " + raw);
        }

        String currency = parts[0].toUpperCase();
        String numPart = parts[1];

        BigDecimal amount;
        if (numPart.endsWith("-")) {
            // Trailing minus indicates an outgoing debit transaction
            amount = new BigDecimal(numPart.substring(0, numPart.length() - 1)).negate();
        } else {
            amount = new BigDecimal(numPart);
        }

        return new ParsedMoney(amount, currency);
    }

    private record ParsedMoney(BigDecimal amount, String currency) {}
}
