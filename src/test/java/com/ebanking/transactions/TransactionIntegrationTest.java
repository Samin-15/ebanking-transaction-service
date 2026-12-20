package com.ebanking.transactions;

import com.ebanking.transactions.repository.TransactionRepository;
import com.ebanking.transactions.service.ExchangeRateService;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;

import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full end-to-end integration test using real PostgreSQL and Apache Kafka containers.
 * Verifies: Kafka Producer -> Kafka Consumer -> Flyway/Postgres -> Authenticated REST API.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Testcontainers
class TransactionIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

    @Container
    @ServiceConnection
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:3.8.0");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TransactionRepository transactionRepository;

    @MockitoBean
    private ExchangeRateService exchangeRateService;

    @Test
    void ingestsTransactionFromKafkaAndServesViaAuthenticatedApi() throws Exception {
        when(exchangeRateService.convert(new BigDecimal("-100.0000"), "GBP", "CHF"))
                .thenReturn(new BigDecimal("-111.50"));

        KafkaTemplate<String, String> producer = new KafkaTemplate<>(
                new DefaultKafkaProducerFactory<>(Map.of(
                        ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
                        ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class,
                        ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class
                ))
        );

        String txId = "it-tx-001";
        String payload = """
                {
                  "id": "it-tx-001",
                  "amount": "GBP 100-",
                  "iban": "CH93-0000-0000-0000-0000-0",
                  "valueDate": "01-10-2020",
                  "description": "Integration test payment"
                }
                """;

        producer.send("bank-transactions", txId, payload).get();

        // Wait until the background Kafka listener persists the record into PostgreSQL
        await().atMost(Duration.ofSeconds(15))
                .until(() -> transactionRepository.findById(txId).isPresent());

        // Query the secured REST API as customer P-0123456789
        mockMvc.perform(get("/api/v1/transactions")
                        .with(jwt().jwt(token -> token.subject("P-0123456789")))
                        .param("month", "2020-10")
                        .param("targetCurrency", "CHF"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value("P-0123456789"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalDebit").value(111.50))
                .andExpect(jsonPath("$.transactions[0].id").value(txId));
    }
}

