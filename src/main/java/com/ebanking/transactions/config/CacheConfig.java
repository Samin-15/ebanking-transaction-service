package com.ebanking.transactions.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

/**
 * Enables Spring caching in a dedicated configuration class so @WebMvcTest slice tests
 * do not require a CacheManager bean.
 */
@Configuration
@EnableCaching
public class CacheConfig {
}
