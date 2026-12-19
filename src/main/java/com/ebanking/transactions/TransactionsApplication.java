package com.ebanking.transactions;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

/**
 * Entry point for the E-Banking Transaction Microservice.
 * Enables Spring's caching abstraction for external exchange rate lookups.
 */

@SpringBootApplication
@EnableCaching
public class TransactionsApplication {

	public static void main(String[] args) {
		SpringApplication.run(TransactionsApplication.class, args);
	}

}
