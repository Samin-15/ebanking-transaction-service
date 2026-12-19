package com.ebanking.transactions.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Retrieves current foreign exchange rates from an external provider and converts monetary amounts.
 * Results are cached in memory via Caffeine to minimize external network latency and rate-limit usage.
 */
@Slf4j
@Service
public class ExchangeRateService {

    private final RestClient restClient;

    public ExchangeRateService(@Value("${app.exchange-rate.base-url}") String baseUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    /**
     * Fetches the current exchange rate between two ISO currency codes via Frankfurter v2 API.
     * Cached by currency pair (e.g., "GBP_CHF").
     */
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

    /**
     * Converts an amount from its source currency into the target currency, rounded to 2 decimal places.
     */
    public BigDecimal convert(BigDecimal amount, String fromCurrency, String toCurrency) {
        BigDecimal rate = getExchangeRate(fromCurrency, toCurrency);
        return amount.multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }

    /** Internal DTO matching the JSON returned by GET /v2/rate/{base}/{quote}. */
    private record RateResponse(String base, String quote, BigDecimal rate) {}
}

