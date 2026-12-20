package com.ebanking.transactions.service;

import com.ebanking.transactions.config.CacheConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.cache.autoconfigure.CacheAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Verifies that Spring's @Cacheable proxy caches exchange rates across repeated conversions.
 */
@SpringBootTest(
        classes = {CacheConfig.class, CacheAutoConfiguration.class, ExchangeRateClient.class, ExchangeRateService.class},
        properties = {
                "app.exchange-rate.base-url=https://api.frankfurter.dev",
                "spring.cache.type=caffeine",
                "spring.cache.caffeine.spec=maximumSize=500,expireAfterWrite=1h"
        }
)
class ExchangeRateCacheTest {

    @Autowired
    private ExchangeRateClient exchangeRateClient;

    @Autowired
    private ExchangeRateService exchangeRateService;

    @Test
    void cachesExchangeRateAcrossMultipleConversions() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://api.frankfurter.dev");
        MockRestServiceServer mockServer = MockRestServiceServer.bindTo(builder).build();
        ReflectionTestUtils.setField(exchangeRateClient, "restClient", builder.build());

        mockServer.expect(once(), requestTo("https://api.frankfurter.dev/v2/rate/gbp/chf"))
                .andRespond(withSuccess("""
                        {"date":"2026-12-20","base":"GBP","quote":"CHF","rate":1.1113}
                        """, MediaType.APPLICATION_JSON));

        BigDecimal first = exchangeRateService.convert(new BigDecimal("100.00"), "GBP", "CHF");
        BigDecimal second = exchangeRateService.convert(new BigDecimal("200.00"), "GBP", "CHF");

        assertThat(first).isEqualByComparingTo("111.13");
        assertThat(second).isEqualByComparingTo("222.26");
        mockServer.verify();
    }
}
