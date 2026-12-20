package com.ebanking.transactions.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Duration;

/**
 * HTTP client for the external FX provider, isolated as a separate Spring bean
 * so @Cacheable proxies intercept every rate lookup cleanly.
 */
@Slf4j
@Component
public class ExchangeRateClient {

    private final RestClient restClient;

    public ExchangeRateClient(@Value("${app.exchange-rate.base-url}") String baseUrl) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        requestFactory.setReadTimeout(Duration.ofSeconds(5));

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    @Cacheable(value = "exchangeRates", key = "#fromCurrency.toUpperCase() + '_' + #toCurrency.toUpperCase()")
    public BigDecimal getExchangeRate(String fromCurrency, String toCurrency) {
        if (fromCurrency.equalsIgnoreCase(toCurrency)) {
            return BigDecimal.ONE;
        }

        log.info("Cache miss: fetching live exchange rate {} -> {} from external API", fromCurrency, toCurrency);
        RateResponse response = restClient.get()
                .uri("/v2/rate/{from}/{to}", fromCurrency.toLowerCase(), toCurrency.toLowerCase())
                .retrieve()
                .body(RateResponse.class);

        if (response == null || response.rate() == null) {
            throw new IllegalStateException("Exchange rate unavailable for " + fromCurrency + " -> " + toCurrency);
        }

        return response.rate();
    }

    private record RateResponse(String base, String quote, BigDecimal rate) {}
}
